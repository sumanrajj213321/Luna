'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');

process.env.YUNA_FIREBASE_PROJECT_ID = 'yuna-test-project';
process.env.PORT = '10000';
delete process.env.FIREBASE_SERVICE_ACCOUNT_JSON;

const { server, rooms, makeCode, cleanChatMessage, cleanPhotoUrl, publicRoom, agoraRtcUid, removePlayerFromRoom, isActiveRoomMember, clearPlayerRoundState, activePlayerCount, canJoinRoom, buildVotingResult, advanceRoomAfterPlayerRemoval, clearPhaseTimer, setPhaseTimer, requireRoom, findActiveRoomForUid, ensureRoomSwitchAllowed } = require('./server');
const { RtcTokenBuilder } = require('agora-token');

test('health endpoint reports process liveness while readiness is separate', async () => {
  if (!server.listening) await new Promise(resolve => server.once('listening', resolve));
  const base = 'http://127.0.0.1:10000';
  const health = await fetch(base + '/api/health');
  assert.equal(health.status, 200);
  assert.deepEqual(await health.json(), {
    ok: true, service: 'yuna-whos-the-spy', firebase: 'ready'
  });
  const ready = await fetch(base + '/api/ready');
  assert.equal(ready.status, 200);
  assert.deepEqual(await ready.json(), {
    ok: true, service: 'yuna-whos-the-spy', firebase: 'ready'
  });
});

test('room chat messages are trimmed, bounded, and stripped of markup/control characters', () => {
  assert.equal(cleanChatMessage('  hello room  '), 'hello room');
  assert.equal(cleanChatMessage('<b>hello</b>'), 'b hello /b');
  assert.equal(cleanChatMessage('line\nnext'), 'line next');
  assert.equal(cleanChatMessage('x'.repeat(240)).length, 200);
  assert.equal(cleanChatMessage('   '), '');
});

test('Yuna profile photos accept HTTPS URLs only', () => {
  assert.equal(cleanPhotoUrl('https://cdn.example.com/avatar.jpg'), 'https://cdn.example.com/avatar.jpg');
  assert.equal(cleanPhotoUrl('http://cdn.example.com/avatar.jpg'), null);
  assert.equal(cleanPhotoUrl('javascript:alert(1)'), null);
  assert.equal(cleanPhotoUrl('not a url'), null);
});

test('room codes are five URL-safe characters', () => {
  const code = makeCode();
  assert.match(code, /^[A-HJ-NP-Z2-9]{5}$/);
  assert.equal(code.length, 5);
});

test('Agora voice identities are stable positive numeric IDs', () => {
  const first = agoraRtcUid('firebase-user-123');
  assert.equal(first, agoraRtcUid('firebase-user-123'));
  assert.ok(Number.isInteger(first) && first > 0);
  assert.notEqual(first, agoraRtcUid('another-firebase-user'));
});

test('Agora token builder can issue a publisher token for a room UID', () => {
  assert.equal(typeof RtcTokenBuilder.buildTokenWithUidAndPrivilege, 'function');
  const token = RtcTokenBuilder.buildTokenWithUidAndPrivilege(
    '0123456789abcdef0123456789abcdef',
    '0123456789abcdef0123456789abcdef',
    'yuna_spy_ABCDE',
    agoraRtcUid('firebase-user-123'),
    3600, 3600, 3600, 0, 0
  );
  assert.equal(typeof token, 'string');
  assert.ok(token.length > 20);
});

test('leaving player is removed and host is reassigned to an online player', () => {
  const room = {
    hostId: 'host',
    players: new Map([
      ['host', { uid: 'host', connected: true }],
      ['next', { uid: 'next', connected: true }],
      ['offline', { uid: 'offline', connected: false }]
    ]),
    votes: new Map([['host', 'next'], ['next', 'offline']]),
    clues: new Map([['host', 'clue from host'], ['next', 'clue from next']])
  };
  const result = removePlayerFromRoom(room, 'host');
  assert.deepEqual(result, { removed: true, empty: false, resetVoters: [] });
  assert.equal(room.players.has('host'), false);
  assert.equal(room.hostId, 'next');
  assert.equal(room.votes.has('host'), false);
  assert.equal(room.clues.has('host'), false);
});

test('room is empty when the last connected player exits', () => {
  const room = {
    hostId: 'host',
    players: new Map([['host', { uid: 'host', connected: true }]]),
    votes: new Map(),
    clues: new Map()
  };
  assert.deepEqual(removePlayerFromRoom(room, 'host'), { removed: true, empty: true, resetVoters: [] });
});

test('offline player round submissions are cleared before the round continues', () => {
  const room = {
    votes: new Map([['offline', 'host'], ['host', 'offline']]),
    clues: new Map([['offline', 'late clue'], ['host', 'host clue']])
  };
  clearPlayerRoundState(room, 'offline');
  assert.equal(room.votes.has('offline'), false);
  assert.equal(room.clues.has('offline'), false);
  assert.equal(room.votes.has('host'), false);
  assert.equal(room.clues.get('host'), 'host clue');
});

test('active player count excludes disconnected players', () => {
  const room = { players: new Map([
    ['online-1', { connected: true }],
    ['offline', { connected: false }],
    ['online-2', { connected: true }]
  ]) };
  assert.equal(activePlayerCount(room), 2);
});

test('disconnect cleanup removes votes cast for the departed player', () => {
  const room = {
    votes: new Map([['departed', 'host'], ['host', 'departed'], ['other', 'host']]),
    clues: new Map([['departed', 'late clue'], ['host', 'host clue']])
  };
  clearPlayerRoundState(room, 'departed');
  assert.deepEqual([...room.votes], [['other', 'host']]);
  assert.equal(room.clues.has('departed'), false);
});

test('voting result correctly identifies a spy majority', () => {
  const room = {
    spyId: 'spy', word: 'Airport', category: 'Places',
    players: new Map([
      ['spy', { name: 'Spy' }],
      ['one', { name: 'One' }],
      ['two', { name: 'Two' }]
    ]),
    votes: new Map([['one', 'spy'], ['two', 'spy']])
  };
  assert.deepEqual(buildVotingResult(room), {
    caught: true, tied: false, spyName: 'Spy', word: 'Airport', category: 'Places',
    votes: [{ name: 'Spy', count: 2 }]
  });
});

test('explicit exit completes the clue phase when all online players submitted', () => {
  const room = {
    phase: 'clues',
    players: new Map([
      ['one', { connected: true }],
      ['two', { connected: true }],
      ['offline', { connected: false }]
    ]),
    clues: new Map([['one', 'clue one'], ['two', 'clue two']])
  };
  assert.deepEqual(advanceRoomAfterPlayerRemoval(room), { event: 'clue:allSubmitted' });
  assert.equal(room.phase, 'clues');
});

test('explicit exit completes voting and creates the result when all online players voted', () => {
  const room = {
    phase: 'voting', spyId: 'spy', word: 'Airport', category: 'Places',
    players: new Map([
      ['spy', { name: 'Spy', connected: true }],
      ['one', { name: 'One', connected: true }],
      ['two', { name: 'Two', connected: true }],
      ['offline', { name: 'Offline', connected: false }]
    ]),
    votes: new Map([['one', 'spy'], ['two', 'spy'], ['spy', 'one']])
  };
  const advance = advanceRoomAfterPlayerRemoval(room);
  assert.equal(room.phase, 'result');
  assert.equal(advance.event, 'game:result');
  assert.equal(advance.payload.caught, true);
  assert.equal(advance.payload.votes.reduce((sum, vote) => sum + vote.count, 0), 3);
  assert.deepEqual(room.lastResult, advance.payload);
});

test('voice access requires the same connected socket to remain in the room', () => {
  const room = {
    players: new Map([
      ['member', { uid: 'member', socketId: 'socket-1', connected: true }]
    ])
  };
  assert.equal(isActiveRoomMember(room, 'member', 'socket-1'), true);
  assert.equal(isActiveRoomMember(room, 'member', 'socket-2'), false);
  room.players.get('member').connected = false;
  assert.equal(isActiveRoomMember(room, 'member', 'socket-1'), false);
  assert.equal(isActiveRoomMember(null, 'member', 'socket-1'), false);
});

test('stale sockets cannot act as the current room member', () => {
  const room = {
    players: new Map([['member', { uid: 'member', socketId: 'new-socket', connected: true }]])
  };
  rooms.set('SOCK1', room);
  const activeSocket = { id: 'new-socket', data: { uid: 'member', roomCode: 'SOCK1' } };
  const staleSocket = { id: 'old-socket', data: { uid: 'member', roomCode: 'SOCK1' } };
  assert.equal(requireRoom(activeSocket), room);
  assert.throws(() => requireRoom(staleSocket), /active room/);
  rooms.delete('SOCK1');
});

test('an active UID cannot open a second room from a stale or separate socket', () => {
  const room = {
    code: 'ROOMA',
    players: new Map([['member', { uid: 'member', socketId: 'current-socket', connected: true }]])
  };
  rooms.set('ROOMA', room);
  const otherSocket = { id: 'other-socket', data: { uid: 'member', roomCode: null } };
  assert.equal(findActiveRoomForUid('member'), room);
  assert.throws(() => ensureRoomSwitchAllowed(otherSocket, null), /Leave your current room/);
  assert.throws(() => ensureRoomSwitchAllowed(otherSocket, 'ROOMB'), /Leave your current room/);
  assert.doesNotThrow(() => ensureRoomSwitchAllowed(otherSocket, 'ROOMA'));
  rooms.delete('ROOMA');
});

test('a connected player cannot silently switch to a second room', () => {
  const room = {
    players: new Map([['member', { uid: 'member', socketId: 'socket', connected: true }]])
  };
  rooms.set('ROOM1', room);
  const socket = { id: 'socket', data: { uid: 'member', roomCode: 'ROOM1' } };
  assert.throws(() => ensureRoomSwitchAllowed(socket, 'ROOM2'), /Leave your current room/);
  assert.equal(socket.data.roomCode, 'ROOM1');
  rooms.delete('ROOM1');
});


test('offline roster entries do not consume the twelve active player seats', () => {
  const room = { players: new Map() };
  for (let i = 0; i < 12; i += 1) room.players.set('offline-' + i, { connected: false });
  assert.equal(activePlayerCount(room), 0);
  room.players.set('online-1', { connected: true });
  room.players.set('online-2', { connected: true });
  assert.equal(activePlayerCount(room), 2);
});

test('rejoining offline player cannot exceed twelve active seats', () => {
  const room = { players: new Map() };
  for (let i = 0; i < 12; i += 1) room.players.set('online-' + i, { connected: true });
  room.players.set('returning', { connected: false });
  assert.equal(canJoinRoom(room, 'returning'), false);
  room.players.get('online-0').connected = false;
  assert.equal(canJoinRoom(room, 'returning'), true);
});

test('room admission caps active players while allowing an already-connected socket replacement', () => {
  const room = { players: new Map() };
  for (let i = 0; i < 12; i += 1) room.players.set('online-' + i, { connected: true });
  room.players.set('offline-returning', { connected: false });
  assert.equal(canJoinRoom(room, 'new-player'), false);
  assert.equal(canJoinRoom(room, 'offline-returning'), false);
  assert.equal(canJoinRoom(room, 'online-0'), true);
  room.players.get('online-0').connected = false;
  assert.equal(canJoinRoom(room, 'online-0'), true);
});

test('public room snapshot never exposes the secret word or spy identity', () => {
  const room = {
    code: 'ABCDE',
    hostId: 'host-user',
    phase: 'clues',
    round: 1,
    spyId: 'spy-user',
    word: 'Airport',
    players: new Map([
      ['host-user', { uid: 'host-user', name: 'Host', connected: true }],
      ['spy-user', { uid: 'spy-user', name: 'Spy', connected: true }]
    ])
  };
  const snapshot = publicRoom(room);
  assert.equal(snapshot.players.length, 2);
  assert.equal(Object.hasOwn(snapshot, 'spyId'), false);
  assert.equal(Object.hasOwn(snapshot, 'word'), false);
});


test('server phase timers move discussion to voting and voting to results', async () => {
  const room = {
    code: 'TIMER1', phase: 'clues', phaseEndsAt: null, phaseTimer: null,
    spyId: 'spy', word: 'Airport', category: 'Places',
    players: new Map([
      ['spy', { name: 'Spy', connected: true }],
      ['one', { name: 'One', connected: true }],
      ['two', { name: 'Two', connected: true }]
    ]),
    votes: new Map(), clues: new Map()
  };
  rooms.set(room.code, room);
  try {
    setPhaseTimer(room, 'clues', 10);
    await new Promise(resolve => setTimeout(resolve, 30));
    assert.equal(room.phase, 'voting');
    assert.equal(typeof room.phaseEndsAt, 'number');
    assert.ok(room.phaseTimer);

    room.votes.set('one', 'two');
    setPhaseTimer(room, 'voting', 10);
    await new Promise(resolve => setTimeout(resolve, 30));
    assert.equal(room.phase, 'result');
    assert.equal(room.lastResult.caught, false);
    assert.equal(room.phaseEndsAt, null);
    assert.equal(room.phaseTimer, null);
  } finally {
    clearPhaseTimer(room);
    rooms.delete(room.code);
  }
});

test('player-removal completion cancels the active voting deadline', () => {
  const room = {
    code: 'TIMER2', phase: 'voting', phaseEndsAt: null, phaseTimer: null,
    spyId: 'spy', word: 'Airport', category: 'Places',
    players: new Map([
      ['spy', { name: 'Spy', connected: true }],
      ['one', { name: 'One', connected: true }]
    ]),
    votes: new Map([['spy', 'one'], ['one', 'spy']]), clues: new Map()
  };
  rooms.set(room.code, room);
  try {
    setPhaseTimer(room, 'voting', 10_000);
    assert.ok(room.phaseTimer);
    const advance = advanceRoomAfterPlayerRemoval(room);
    assert.equal(advance.event, 'game:result');
    assert.equal(room.phase, 'result');
    assert.equal(room.phaseEndsAt, null);
    assert.equal(room.phaseTimer, null);
  } finally {
    clearPhaseTimer(room);
    rooms.delete(room.code);
  }
});

test.after(async () => {
  rooms.clear();
  if (server.listening) await new Promise(resolve => server.close(resolve));
});
