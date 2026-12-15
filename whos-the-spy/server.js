'use strict';

const path = require('node:path');
const crypto = require('node:crypto');
const http = require('node:http');
const express = require('express');
const { Server } = require('socket.io');
const admin = require('firebase-admin');

const PORT = Number(process.env.PORT || 10000);
const PROJECT_ID = process.env.YUNA_FIREBASE_PROJECT_ID;
let firebaseReady = false;
let firebaseInitError = null;
let firebaseInitPromise;

// Firebase initialization is deliberately separated from the HTTP listener.
// Render can reach /api/health immediately; the endpoint reports 503 until
// Firebase credentials have actually initialized, rather than timing out.
function initializeFirebase() {
  if (firebaseInitPromise) return firebaseInitPromise;
  firebaseInitPromise = Promise.resolve().then(() => {
    if (!PROJECT_ID) throw new Error('YUNA_FIREBASE_PROJECT_ID is required.');
    if (!admin.apps.length) {
      const serviceAccountJson = process.env.FIREBASE_SERVICE_ACCOUNT_JSON;
      const credential = serviceAccountJson
        ? admin.credential.cert(JSON.parse(serviceAccountJson))
        : admin.credential.applicationDefault();
      admin.initializeApp({ credential, projectId: PROJECT_ID });
    }
    firebaseReady = true;
    console.log('Firebase Admin initialized for project:', PROJECT_ID);
    return true;
  }).catch(error => {
    firebaseInitError = error;
    console.error('Firebase Admin initialization failed:', error.message);
    throw error;
  });
  return firebaseInitPromise;
}
const app = express();
app.disable('x-powered-by');
// Liveness stays HTTP 200 so Render can confirm the process is alive even
// while Firebase credentials are initializing. Readiness is checked separately.
app.get('/api/health', (_req, res) => {
  res.set('Cache-Control', 'no-store');
  res.status(200).json({
    ok: true,
    service: 'yuna-whos-the-spy',
    firebase: firebaseReady ? 'ready' : 'initializing'
  });
});
app.get('/api/ready', (_req, res) => {
  res.set('Cache-Control', 'no-store');
  res.status(firebaseReady ? 200 : 503).json({
    ok: firebaseReady,
    service: 'yuna-whos-the-spy',
    firebase: firebaseReady ? 'ready' : 'initializing',
    ...(firebaseInitError ? { error: 'Firebase Admin initialization failed' } : {})
  });
});
app.use(express.static(path.join(__dirname, 'public'), { etag: true, maxAge: '1h' }));
app.get('/api/config', (_req, res) => res.json({ game: "Who's the Spy", minPlayers: 3, maxPlayers: 12 }));

const server = http.createServer(app);
const io = new Server(server, {
  cors: { origin: false },
  transports: ['websocket', 'polling'],
  maxHttpBufferSize: 16 * 1024
});

const WORD_PAIRS = [
  ['Airport', 'Train Station', 'Places'], ['Pizza', 'Burger', 'Food'],
  ['Dolphin', 'Shark', 'Animals'], ['Guitar', 'Piano', 'Music'],
  ['Volcano', 'Mountain', 'Nature'], ['Library', 'Museum', 'Places'],
  ['Basketball', 'Football', 'Sports'], ['Moon', 'Mars', 'Space'],
  ['Camera', 'Telescope', 'Objects'], ['Tea', 'Coffee', 'Drinks'],
  ['Castle', 'Palace', 'Places'], ['Eagle', 'Owl', 'Animals'],
  ['Rain', 'Snow', 'Weather'], ['Sculpture', 'Painting', 'Art'],
  ['Bus', 'Metro', 'Transport'], ['Waterfall', 'River', 'Nature']
];
const rooms = new Map();
const NAME_LIMIT = 20;
const CODE_CHARS = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

function agoraRtcUid(firebaseUid) {
  const digest = crypto.createHash('sha256').update(firebaseUid).digest();
  return (digest.readUInt32BE(0) & 0x7fffffff) || 1;
}

function makeCode() {
  let code;
  do {
    code = Array.from({ length: 5 }, () => CODE_CHARS[Math.floor(Math.random() * CODE_CHARS.length)]).join('');
  } while (rooms.has(code));
  return code;
}
function cleanName(value, fallback) {
  const name = String(value || '').replace(/[<>\u0000-\u001f]/g, '').trim().slice(0, NAME_LIMIT);
  return name || fallback;
}
function cleanPhotoUrl(value) {
  try {
    const url = new URL(String(value || ''));
    return url.protocol === 'https:' ? url.href.slice(0, 2048) : null;
  } catch (_) { return null; }
}
function cleanChatMessage(value) {
  return String(value || '').replace(/[<>\u0000-\u001f]/g, ' ').replace(/\s+/g, ' ').trim().slice(0, 200);
}
function removePlayerFromRoom(room, uid) {
  if (!room.players.has(uid)) return { removed: false, empty: ![...room.players.values()].some(p => p.connected), resetVoters: [] };
  room.players.delete(uid);
  // A departed player must not leave a stale clue or vote that can affect
  // completion checks or the result for the remaining players.
  const resetVoters = clearPlayerRoundState(room, uid);
  if (room.hostId === uid) {
    const next = [...room.players.values()].find(p => p.connected);
    if (next) room.hostId = next.uid;
  }
  return { removed: true, empty: ![...room.players.values()].some(p => p.connected), resetVoters };
}
function isActiveRoomMember(room, uid, socketId) {
  const player = room && room.players.get(uid);
  return !!player && player.connected && player.socketId === socketId;
}
function clearPlayerRoundState(room, uid) {
  const resetVoters = [];
  room.votes.delete(uid);
  for (const [voterId, targetId] of room.votes) {
    if (targetId === uid) {
      room.votes.delete(voterId);
      resetVoters.push(voterId);
    }
  }
  room.clues.delete(uid);
  return resetVoters;
}
function notifyVoteResets(room, voterIds) {
  for (const voterId of voterIds) {
    const player = room.players.get(voterId);
    const voterSocket = player && io.sockets.sockets.get(player.socketId);
    if (voterSocket) voterSocket.emit('vote:reset');
  }
}
function activePlayerCount(room) {
  return [...room.players.values()].filter(player => player.connected).length;
}
function canJoinRoom(room, uid) {
  const existing = room.players.get(uid);
  return !!(existing && existing.connected) || activePlayerCount(room) < 12;
}
function buildVotingResult(room) {
  const counts = {};
  for (const id of room.votes.values()) counts[id] = (counts[id] || 0) + 1;
  const top = Object.entries(counts).sort((a, b) => b[1] - a[1]);
  const tied = top.length > 1 && top[0][1] === top[1][1];
  const caught = top.length > 0 && !tied && top[0][0] === room.spyId;
  return {
    caught, tied, spyName: room.players.get(room.spyId)?.name || 'Spy',
    word: room.word, category: room.category,
    votes: Object.entries(counts).map(([uid, count]) => ({
      name: room.players.get(uid)?.name || 'Player', count
    }))
  };
}
function advanceRoomAfterPlayerRemoval(room) {
  if (room.phase === 'clues' && room.clues.size >= activePlayerCount(room)) {
    return { event: 'clue:allSubmitted' };
  }
  if (room.phase === 'voting' && room.votes.size >= activePlayerCount(room)) {
    room.phase = 'result';
    clearPhaseTimer(room);
    room.phaseEndsAt = null;
    room.lastResult = buildVotingResult(room);
    return { event: 'game:result', payload: room.lastResult };
  }
  return null;
}
function publicRoom(room) {
  return {
    code: room.code, hostId: room.hostId, phase: room.phase, round: room.round, phaseEndsAt: room.phaseEndsAt || null,
    players: [...room.players.values()].map(p => ({ uid: p.uid, name: p.name, photoURL: p.photoURL || null, connected: p.connected })),
    minPlayers: 3, maxPlayers: 12
  };
}
function sendRoom(room) { io.to(room.code).emit('room:update', publicRoom(room)); }
function clearPhaseTimer(room) {
  if (room.phaseTimer) clearTimeout(room.phaseTimer);
  room.phaseTimer = null;
}
function setPhaseTimer(room, phase, durationMs) {
  clearPhaseTimer(room);
  room.phaseEndsAt = Date.now() + durationMs;
  room.phaseTimer = setTimeout(() => {
    if (rooms.get(room.code) !== room || room.phase !== phase) return;
    if (phase === 'clues') {
      room.phase = 'voting';
      room.votes.clear();
      setPhaseTimer(room, 'voting', 30_000);
      sendRoom(room);
    } else if (phase === 'voting') {
      room.phase = 'result';
      room.lastResult = buildVotingResult(room);
      room.phaseEndsAt = null;
      room.phaseTimer = null;
      io.to(room.code).emit('game:result', room.lastResult);
      sendRoom(room);
    }
  }, durationMs);
  room.phaseTimer.unref?.();
}
function sendPrivateRoles(room) {
  for (const player of room.players.values()) {
    const socket = io.sockets.sockets.get(player.socketId);
    if (socket) socket.emit('game:role', {
      role: player.uid === room.spyId ? 'spy' : 'player',
      word: player.uid === room.spyId ? null : room.word,
      category: room.category,
      round: room.round
    });
  }
}
function findActiveRoomForUid(uid) {
  for (const room of rooms.values()) {
    const player = room.players.get(uid);
    if (player && player.connected) return room;
  }
  return null;
}
function ensureRoomSwitchAllowed(socket, targetCode = null) {
  const activeRoom = findActiveRoomForUid(socket.data.uid);
  if (activeRoom && activeRoom.code !== targetCode) {
    throw new Error('Leave your current room before joining another one.');
  }
  const currentCode = socket.data.roomCode;
  if (!currentCode || currentCode === targetCode) return;
  const currentRoom = rooms.get(currentCode);
  if (currentRoom && isActiveRoomMember(currentRoom, socket.data.uid, socket.id)) {
    throw new Error('Leave your current room before joining another one.');
  }
  socket.data.roomCode = null;
}
function replacePlayerSocket(room, player, socket) {
  const previousSocketId = player.socketId;
  if (previousSocketId && previousSocketId !== socket.id) {
    const previousSocket = io.sockets.sockets.get(previousSocketId);
    if (previousSocket) {
      previousSocket.data.roomCode = null;
      previousSocket.disconnect(true);
    }
  }
  player.socketId = socket.id;
  player.connected = true;
  player.photoURL = socket.data.photoURL || player.photoURL || null;
  socket.data.roomCode = room.code;
}
function requireRoom(socket) {
  const code = socket.data.roomCode;
  const room = code && rooms.get(code);
  if (!isActiveRoomMember(room, socket.data.uid, socket.id)) {
    throw new Error('You are not in an active room.');
  }
  return room;
}
function requireHost(socket, room) {
  if (room.hostId !== socket.data.uid) throw new Error('Only the room host can do that.');
}
function emitError(socket, error) {
  socket.emit('game:error', { message: error.message || 'Something went wrong.' });
}

io.use(async (socket, next) => {
  try {
    await initializeFirebase();
    const token = socket.handshake.auth && socket.handshake.auth.firebaseToken;
    if (typeof token !== 'string' || token.length < 40 || token.length > 10000) throw new Error('Sign in to Yuna before playing.');
    const decoded = await admin.auth().verifyIdToken(token, true);
    socket.data.uid = decoded.uid;
    socket.data.displayName = cleanName(decoded.name, 'Player');
    socket.data.photoURL = cleanPhotoUrl(decoded.picture);
    next();
  } catch (_error) {
    next(new Error('Yuna sign-in could not be verified. Please sign in again.'));
  }
});

io.on('connection', socket => {
  socket.emit('session:ready', { uid: socket.data.uid });

  // Only authenticated members of the active game room can obtain an Agora token.
  // The App Certificate stays server-side; clients never choose a UID or publish role.
  socket.on('voice:token', async () => {
    try {
      const room = requireRoom(socket);
      const player = room.players.get(socket.data.uid);
      if (!player || !player.connected) throw new Error('Join the game room before enabling voice chat.');
      if (!process.env.AGORA_APP_ID || !process.env.AGORA_APP_CERTIFICATE) {
        throw new Error('Voice chat is not configured on the game server yet.');
      }
      const { RtcTokenBuilder } = await import('agora-token');
      // A player may leave while the async Agora module is loading. Re-check
      // membership before minting a token so an exited socket gets no access.
      if (!socket.connected || socket.data.roomCode !== room.code ||
          rooms.get(room.code) !== room ||
          !isActiveRoomMember(room, socket.data.uid, socket.id)) {
        throw new Error('You left the game room before voice access was ready.');
      }
      const rtcUid = agoraRtcUid(socket.data.uid);
      const channelName = 'yuna_spy_' + room.code;
      const ttl = 3600;
      const token = RtcTokenBuilder.buildTokenWithUidAndPrivilege(
        process.env.AGORA_APP_ID,
        process.env.AGORA_APP_CERTIFICATE,
        channelName,
        rtcUid,
        ttl,
        ttl,
        ttl,
        0,
        0
      );
      if (!token) throw new Error('Voice authorization could not be created.');
      socket.emit('voice:token:ready', {
        appId: process.env.AGORA_APP_ID,
        channelName,
        uid: rtcUid,
        token,
        expiresIn: ttl
      });
    } catch (error) {
      socket.emit('voice:token:error', { message: error.message || 'Voice chat is unavailable.' });
    }
  });

  socket.on('room:quickMatch', (payload = {}) => {
    try {
      ensureRoomSwitchAllowed(socket);
      let room = [...rooms.values()]
        .filter(candidate => candidate.phase === 'lobby' && activePlayerCount(candidate) < 12)
        .sort((a, b) => a.createdAt - b.createdAt)[0];
      if (!room) {
        const code = makeCode();
        room = {
          code, hostId: socket.data.uid, phase: 'lobby', round: 0,
          players: new Map(), spyId: null, word: null, category: null, lastResult: null,
          votes: new Map(), clues: new Map(), createdAt: Date.now()
        };
        rooms.set(code, room);
      }
      const existing = room.players.get(socket.data.uid);
      if (existing) replacePlayerSocket(room, existing, socket);
      else {
        room.players.set(socket.data.uid, {
          uid: socket.data.uid,
          name: cleanName(payload.name, socket.data.displayName),
          photoURL: socket.data.photoURL,
          socketId: socket.id, connected: true
        });
        socket.data.roomCode = room.code;
      }
      socket.join(room.code);
      socket.emit('room:joined', { code: room.code, quickMatch: true });
      if (room.phase === 'lobby' && activePlayerCount(room) >= 3) {
        const players = [...room.players.values()].filter(player => player.connected);
        const pair = WORD_PAIRS[Math.floor(Math.random() * WORD_PAIRS.length)];
        room.spyId = players[Math.floor(Math.random() * players.length)].uid;
        room.word = pair[0];
        room.category = pair[2];
        room.phase = 'clues';
        room.round += 1;
        setPhaseTimer(room, 'clues', 90_000);
        room.votes.clear();
        room.clues.clear();
        room.lastResult = null;
        room.spyGuessUsed = false;
        sendPrivateRoles(room);
      }
      sendRoom(room);
    } catch (error) { emitError(socket, error); }
  });

  socket.on('room:create', (payload = {}) => {
    try {
      ensureRoomSwitchAllowed(socket);
      const code = makeCode();
      const room = {
        code, hostId: socket.data.uid, phase: 'lobby', round: 0,
        players: new Map(), spyId: null, word: null, category: null, lastResult: null,
        votes: new Map(), clues: new Map(), createdAt: Date.now()
      };
      room.players.set(socket.data.uid, {
        uid: socket.data.uid,
        name: cleanName(payload.name, socket.data.displayName),
        photoURL: socket.data.photoURL,
        socketId: socket.id, connected: true
      });
      rooms.set(code, room);
      socket.join(code);
      socket.data.roomCode = code;
      socket.emit('room:created', { code });
      sendRoom(room);
    } catch (error) { emitError(socket, error); }
  });

  socket.on('room:rejoin', (payload = {}) => {
    try {
      const code = String(payload.code || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 5);
      const room = rooms.get(code);
      const player = room && room.players.get(socket.data.uid);
      if (!room || !player) throw new Error('Your previous room is no longer available. Join again with its code.');
      if (!canJoinRoom(room, socket.data.uid)) throw new Error('This room is full. Wait for a player to leave, then rejoin.');
      ensureRoomSwitchAllowed(socket, code);
      replacePlayerSocket(room, player, socket);
      socket.join(code);
      socket.emit('room:rejoined', { code });
      if (room.phase === 'clues' || room.phase === 'voting') {
        socket.emit('game:role', {
          role: player.uid === room.spyId ? 'spy' : 'player',
          word: player.uid === room.spyId ? null : room.word,
          category: room.category,
          round: room.round
        });
      }
      sendRoom(room);
      if (room.phase === 'clues' || room.phase === 'voting') {
        socket.emit('game:restore', {
          phase: room.phase,
          hasClue: room.clues.has(player.uid),
          hasVoted: room.votes.has(player.uid),
          clues: [...room.clues.entries()].map(([uid, clue]) => ({
            name: room.players.get(uid)?.name || 'Player', clue
          }))
        });
      }
      if (room.phase === 'result' && room.lastResult) {
        socket.emit('game:result', room.lastResult);
      }
    } catch (error) { emitError(socket, error); }
  });

  socket.on('room:join', (payload = {}) => {
    try {
      const code = String(payload.code || '').toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 5);
      const room = rooms.get(code);
      if (!room) throw new Error('Room not found. Check the code and try again.');
      ensureRoomSwitchAllowed(socket, code);
      if (room.phase !== 'lobby') throw new Error('This game has already started.');
      const existing = room.players.get(socket.data.uid);
      // Offline members remain in the roster for reconnects, but must not
      // consume a live seat or prevent a new player from joining.
      if (!canJoinRoom(room, socket.data.uid)) throw new Error('This room is full.');
      if (existing) {
        replacePlayerSocket(room, existing, socket);
      } else {
        room.players.set(socket.data.uid, {
          uid: socket.data.uid,
          name: cleanName(payload.name, socket.data.displayName),
          photoURL: socket.data.photoURL,
          socketId: socket.id, connected: true
        });
        socket.data.roomCode = code;
      }
      socket.join(code);
      socket.emit('room:joined', { code });
      sendRoom(room);
    } catch (error) { emitError(socket, error); }
  });

  socket.on('chat:send', (payload = {}) => {
    try {
      const room = requireRoom(socket);
      const message = cleanChatMessage(payload.message);
      if (!message) throw new Error('Write a message first.');
      socket.to(room.code).emit('chat:message', {
        name: room.players.get(socket.data.uid)?.name || 'Player',
        message,
        sentAt: Date.now()
      });
      socket.emit('chat:message', {
        name: room.players.get(socket.data.uid)?.name || 'Player',
        message,
        sentAt: Date.now()
      });
    } catch (error) { emitError(socket, error); }
  });

  socket.on('game:start', () => {
    try {
      const room = requireRoom(socket);
      requireHost(socket, room);
      if (room.phase !== 'lobby') throw new Error('The game is already running.');
      const players = [...room.players.values()].filter(p => p.connected);
      if (players.length < 3) throw new Error('At least 3 players are needed.');
      if (players.length > 12) throw new Error('A game can have up to 12 players.');
      const pair = WORD_PAIRS[Math.floor(Math.random() * WORD_PAIRS.length)];
      room.spyId = players[Math.floor(Math.random() * players.length)].uid;
      room.word = pair[0];
      room.category = pair[2];
      room.phase = 'clues';
      room.round += 1;
      setPhaseTimer(room, 'clues', 90_000);
      room.votes.clear();
      room.clues.clear();
      room.lastResult = null;
      room.spyGuessUsed = false;
      sendPrivateRoles(room);
      sendRoom(room);
    } catch (error) { emitError(socket, error); }
  });

  socket.on('clue:submit', (payload = {}) => {
    try {
      const room = requireRoom(socket);
      if (room.phase !== 'clues') throw new Error('Clues are not being collected now.');
      const clue = String(payload.clue || '').replace(/[<>\u0000-\u001f]/g, '').trim().slice(0, 60);
      if (!clue) throw new Error('Write a short clue first.');
      if (room.clues.has(socket.data.uid)) throw new Error('You already submitted a clue this round.');
      room.clues.set(socket.data.uid, clue);
      socket.emit('clue:accepted');
      io.to(room.code).emit('clue:posted', { name: room.players.get(socket.data.uid).name, clue });
      if (room.clues.size >= activePlayerCount(room)) {
        io.to(room.code).emit('clue:allSubmitted');
      }
    } catch (error) { emitError(socket, error); }
  });

  socket.on('spy:guess', (payload = {}) => {
    try {
      const room = requireRoom(socket);
      if (room.phase !== 'clues') throw new Error('The Spy can only guess during the clue round.');
      if (socket.data.uid !== room.spyId) throw new Error('Only the Spy can make a secret-word guess.');
      if (room.spyGuessUsed) throw new Error('You already used your word guess this round.');
      const guess = String(payload.word || '').trim().toLocaleLowerCase();
      if (!guess || guess.length > 60) throw new Error('Enter a valid word guess.');
      room.spyGuessUsed = true;
      const correct = guess === String(room.word || '').trim().toLocaleLowerCase();
      if (correct) {
        room.phase = 'result';
        clearPhaseTimer(room);
        room.phaseEndsAt = null;
        room.lastResult = {
          caught: false, tied: false, spyGuessed: true,
          spyName: room.players.get(room.spyId)?.name || 'Spy',
          word: room.word, category: room.category, votes: []
        };
        io.to(room.code).emit('game:result', room.lastResult);
        sendRoom(room);
      } else {
        socket.emit('spy:guess:result', { correct: false, message: 'Not quite. Keep your identity hidden and continue listening.' });
      }
    } catch (error) { emitError(socket, error); }
  });

  socket.on('game:beginVoting', () => {
    try {
      const room = requireRoom(socket);
      requireHost(socket, room);
      if (room.phase !== 'clues') throw new Error('The game is not in the clue phase.');
      room.phase = 'voting';
      room.votes.clear();
      setPhaseTimer(room, 'voting', 30_000);
      sendRoom(room);
    } catch (error) { emitError(socket, error); }
  });

  socket.on('vote:submit', (payload = {}) => {
    try {
      const room = requireRoom(socket);
      if (room.phase !== 'voting') throw new Error('Voting is not open.');
      const target = String(payload.target || '');
      const targetPlayer = room.players.get(target);
      if (!targetPlayer || !targetPlayer.connected || target === socket.data.uid) throw new Error('Choose another online player.');
      if (room.votes.has(socket.data.uid)) throw new Error('You have already voted.');
      room.votes.set(socket.data.uid, target);
      socket.emit('vote:received');
      if (room.votes.size >= activePlayerCount(room)) {
        room.phase = 'result';
        clearPhaseTimer(room);
        room.phaseEndsAt = null;
        room.lastResult = buildVotingResult(room);
        io.to(room.code).emit('game:result', room.lastResult);
        sendRoom(room);
      }
    } catch (error) { emitError(socket, error); }
  });

  socket.on('game:nextRound', () => {
    try {
      const room = requireRoom(socket);
      requireHost(socket, room);
      if (room.phase !== 'result') throw new Error('Finish the current round first.');
      clearPhaseTimer(room);
      room.phaseEndsAt = null;
      room.phase = 'lobby';
      room.spyId = null; room.word = null; room.category = null;
      room.votes.clear(); room.clues.clear(); room.lastResult = null;
      room.spyGuessUsed = false;
      sendRoom(room);
    } catch (error) { emitError(socket, error); }
  });

  socket.on('room:leave', () => {
    try {
      const code = socket.data.roomCode;
      const room = code && rooms.get(code);
      if (!room) return;
      const player = room.players.get(socket.data.uid);
      if (player && player.socketId === socket.id) {
        const result = removePlayerFromRoom(room, socket.data.uid);
        if (result.empty) {
          clearPhaseTimer(room);
          room.phaseEndsAt = null;
          rooms.delete(code);
        } else {
          notifyVoteResets(room, result.resetVoters);
          const advance = advanceRoomAfterPlayerRemoval(room);
          if (advance) io.to(room.code).emit(advance.event, advance.payload);
          sendRoom(room);
        }
      }
      socket.leave(code);
      socket.data.roomCode = null;
    } catch (error) { emitError(socket, error); }
  });

  socket.on('disconnect', () => {
    const room = socket.data.roomCode && rooms.get(socket.data.roomCode);
    if (!room) return;
    const player = room.players.get(socket.data.uid);
    if (player && player.socketId === socket.id) {
      player.connected = false;
      // Disconnects are temporarily retained for rejoin, but their current
      // round submissions are invalidated while they are offline.
      const resetVoters = clearPlayerRoundState(room, socket.data.uid);
      if (room.hostId === socket.data.uid) {
        const next = [...room.players.values()].find(p => p.connected);
        if (next) room.hostId = next.uid;
      }
      if (activePlayerCount(room) === 0) {
        clearPhaseTimer(room);
        room.phaseEndsAt = null;
        rooms.delete(room.code);
      } else {
        notifyVoteResets(room, resetVoters);
        // A disconnect can make the remaining submissions complete.
        const advance = advanceRoomAfterPlayerRemoval(room);
        if (advance) io.to(room.code).emit(advance.event, advance.payload);
        sendRoom(room);
      }
    }
  });
});

server.listen(PORT, '0.0.0.0', () => {
  const address = server.address();
  console.log(`Who's the Spy HTTP listener ready on ${typeof address === 'object' && address ? address.address : 'unknown'}:${typeof address === 'object' && address ? address.port : PORT}`);
  initializeFirebase().catch(() => {
    // Keep the HTTP process alive so health/logs expose the exact readiness
    // failure. Socket authentication remains blocked until Firebase is ready.
  });
});

module.exports = { app, server, io, rooms, WORD_PAIRS, makeCode, cleanChatMessage, cleanPhotoUrl, publicRoom, agoraRtcUid, removePlayerFromRoom, isActiveRoomMember, clearPlayerRoundState, activePlayerCount, canJoinRoom, buildVotingResult, advanceRoomAfterPlayerRemoval, clearPhaseTimer, setPhaseTimer, requireRoom, findActiveRoomForUid, ensureRoomSwitchAllowed };
