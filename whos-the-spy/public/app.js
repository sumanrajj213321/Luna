(() => {
  const $ = id => document.getElementById(id);
  const sections = ['signin','lobby','room','game','rules'];
  let socket = null, uid = null, room = null, isHost = false, myRole = null, hasClue = false, hasVoted = false, roomPhase = 'lobby', voiceAutoAttempted = false, userMuted = false, exitingRoom = false;
  let agoraClient = null, localAudioTrack = null, voiceJoined = false, voiceMuted = false, voiceBusy = false, wantsVoice = false, voiceGeneration = 0, phaseEndsAt = null;
  const show = id => sections.forEach(name => $(name).classList.toggle('hidden', name !== id));
  const error = message => { $('lobbyError').textContent = message || ''; };
  const send = (event, payload) => { if (socket?.connected) socket.emit(event, payload || {}); };
  function voiceStatus(message) { $('voiceStatus').textContent = message; }
  let agoraSdkPromise = null;
  function ensureAgoraSdk() {
    if (window.AgoraRTC) return Promise.resolve(window.AgoraRTC);
    if (agoraSdkPromise) return agoraSdkPromise;
    agoraSdkPromise = new Promise((resolve, reject) => {
      const script = document.createElement('script');
      script.src = 'https://download.agora.io/sdk/release/AgoraRTC_N-4.23.4.js';
      script.async = true;
      script.onload = () => window.AgoraRTC ? resolve(window.AgoraRTC) : reject(new Error('Voice SDK did not initialize.'));
      script.onerror = () => { agoraSdkPromise = null; reject(new Error('Voice SDK could not load. Check your connection.')); };
      document.head.appendChild(script);
    });
    return agoraSdkPromise;
  }
  function syncMicForPhase() {
    if (!localAudioTrack) return;
    const votingMuted = roomPhase === 'voting';
    localAudioTrack.setEnabled(!userMuted && !votingMuted).catch(() => {
      voiceStatus('Microphone state could not be updated. Check microphone permission.');
    });
    $('voiceMute').disabled = votingMuted;
    $('voiceMute').textContent = votingMuted ? 'Muted during voting' : (userMuted ? 'Unmute mic' : 'Mute mic');
    if (votingMuted) voiceStatus('Voice connected · Microphones muted during voting');
    else if (voiceJoined) voiceStatus(userMuted ? 'Voice connected · Your mic is muted' : 'Voice connected · Discussion is open');
  }
  async function exitRoom() {
    if (!room || exitingRoom) return;
    exitingRoom = true;
    await leaveVoice();
    if (socket?.connected) socket.emit('room:leave');
    room = null;
    roomPhase = 'lobby';
    phaseEndsAt = null;
    isHost = false;
    myRole = null;
    voiceAutoAttempted = false;
    hasClue = false;
    hasVoted = false;
    $('exitRoom').classList.add('hidden');
    $('voiceStatus').textContent = 'You left the game room';
    show('lobby');
    exitingRoom = false;
  }
  function requestVoiceConnection() {
    if (exitingRoom || voiceAutoAttempted || voiceJoined || voiceBusy || !room || !socket?.connected) return;
    wantsVoice = true;
    voiceAutoAttempted = true;
    voiceBusy = true;
    $('voiceJoin').disabled = true;
    voiceStatus('Connecting room voice…');
    socket.emit('voice:token');
  }
  async function leaveVoice() {
    wantsVoice = false;
    ++voiceGeneration;
    const track = localAudioTrack;
    const client = agoraClient;
    localAudioTrack = null;
    agoraClient = null;
    if (track) { try { track.stop(); track.close(); } catch (_) {} }
    if (client) { try { await client.leave(); } catch (_) {} }
    voiceJoined = false; voiceMuted = false; voiceBusy = false;
    $('voiceJoin').disabled = false; $('voiceJoin').textContent = 'Join voice';
    $('voiceMute').disabled = true; $('voiceMute').textContent = 'Mute mic';
  }
  async function joinVoiceWithToken(data) {
    if (!wantsVoice || exitingRoom || !room || !socket?.connected) { voiceBusy = false; return; }
    const generation = voiceGeneration;
    try { await ensureAgoraSdk(); }
    catch (sdkError) {
      if (generation === voiceGeneration) {
        voiceStatus(sdkError.message || 'Voice SDK could not load. Check connection.');
        voiceBusy = false;
        $('voiceJoin').disabled = false;
      }
      return;
    }
    if (generation !== voiceGeneration || !wantsVoice || exitingRoom || !room || !socket?.connected) { voiceBusy = false; return; }
    let client = null, track = null;
    const isCurrent = () => generation === voiceGeneration && wantsVoice && !exitingRoom && !!room && !!socket?.connected;
    try {
      client = window.AgoraRTC.createClient({ mode: 'rtc', codec: 'vp8' });
      agoraClient = client;
      client.on('token-privilege-will-expire', () => { if (isCurrent() && socket?.connected) socket.emit('voice:token'); });
      client.on('user-published', async (user, mediaType) => {
        if (!isCurrent()) return;
        await client.subscribe(user, mediaType);
        if (isCurrent() && mediaType === 'audio') user.audioTrack.play();
      });
      await client.join(data.appId, data.channelName, data.token, data.uid);
      if (!isCurrent()) { await client.leave().catch(() => {}); if (agoraClient === client) agoraClient = null; voiceBusy = false; return; }
      track = await window.AgoraRTC.createMicrophoneAudioTrack();
      if (!isCurrent()) { track.stop(); track.close(); await client.leave().catch(() => {}); if (agoraClient === client) agoraClient = null; voiceBusy = false; return; }
      localAudioTrack = track;
      await client.publish([track]);
      if (!isCurrent()) {
        track.stop(); track.close();
        if (localAudioTrack === track) localAudioTrack = null;
        await client.leave().catch(() => {});
        if (agoraClient === client) agoraClient = null;
        voiceBusy = false; voiceJoined = false; return;
      }
      voiceJoined = true; userMuted = false; voiceBusy = false;
      $('voiceJoin').disabled = false; $('voiceJoin').textContent = 'Leave voice';
      $('voiceMute').disabled = false; $('voiceMute').textContent = 'Mute mic';
      syncMicForPhase();
    } catch (e) {
      if (track) { try { track.stop(); track.close(); } catch (_) {} }
      if (client) { try { await client.leave(); } catch (_) {} }
      if (localAudioTrack === track) localAudioTrack = null;
      if (agoraClient === client) agoraClient = null;
      if (generation === voiceGeneration) {
        voiceJoined = false; voiceBusy = false;
        $('voiceJoin').disabled = false; $('voiceJoin').textContent = 'Join voice';
        $('voiceMute').disabled = true;
        voiceStatus(e.message || 'Could not join voice chat. Allow microphone access and retry.');
      }
    }
  }
  async function toggleVoice() {
    if (voiceBusy) return;
    if (voiceJoined) { await leaveVoice(); voiceStatus('Voice disconnected'); return; }
    if (exitingRoom || !room || !socket?.connected) { voiceStatus('Join a game room first'); return; }
    wantsVoice = true;
    voiceBusy = true; $('voiceJoin').disabled = true; voiceStatus('Requesting secure voice access…');
    socket.emit('voice:token');
  }
  function connect(token) {
    if (socket) socket.disconnect();
    socket = io({ auth: { firebaseToken: token }, transports: ['websocket','polling'] });
    $('connection').textContent = 'Signing in…';
    socket.on('connect', () => {
      $('connection').textContent = 'Connected';
      voiceAutoAttempted = false;
      if (room) {
        send('room:rejoin', {code:room});
      } else {
        // Keep the lobby visible so players can deliberately create or join
        // a room. Do not silently place every newly signed-in player into
        // an unrelated quick-match room.
        error('');
        show('lobby');
      }
    });
    socket.on('session:ready', data => { uid = data.uid; });
    socket.on('connect_error', e => { $('connection').textContent = 'Sign-in needed'; show('signin'); $('signin').querySelector('p').textContent = e.message || 'Could not verify your Yuna account.'; });
    socket.on('disconnect', () => { $('connection').textContent = 'Reconnecting…'; wantsVoice = false; if (voiceJoined || voiceBusy) leaveVoice(); voiceAutoAttempted = false; });
    socket.on('voice:token:ready', async data => {
      if (!wantsVoice || exitingRoom || !room || !socket?.connected) { voiceBusy = false; return; }
      if (voiceJoined && agoraClient) {
        try { await agoraClient.renewToken(data.token); voiceStatus('Voice connection renewed'); }
        catch (e) { voiceStatus(e.message || 'Voice token renewal failed'); }
      } else {
        joinVoiceWithToken(data);
      }
    });
    socket.on('voice:token:error', data => { voiceBusy = false; $('voiceJoin').disabled = false; voiceStatus(data.message || 'Voice chat is unavailable'); });
    socket.on('chat:message', data => {
      const row = document.createElement('p');
      const name = document.createElement('strong');
      name.textContent = (data.name || 'Player') + ': ';
      const message = document.createElement('span');
      message.textContent = data.message || '';
      row.append(name, message);
      $('roomMessages').append(row);
      $('room-chat').scrollTop = $('room-chat').scrollHeight;
    });
    socket.on('game:error', e => {
      error(e.message);
      // If the server restarted or expired this in-memory room, don't leave
      // the client trapped in a stale room view after reconnect.
      if (room && /previous room is no longer available/i.test(e.message || '')) {
        room = null;
        roomPhase = 'lobby';
        isHost = false;
        myRole = null;
        hasClue = false;
        hasVoted = false;
        voiceAutoAttempted = false;
        leaveVoice();
        $('exitRoom').classList.add('hidden');
        voiceStatus('Previous room expired. Create a new room or join a friend with a room code.');
        error('Your previous room is no longer available. Create a new room or enter a friend’s code.');
        show('lobby');
      }
    });
    socket.on('room:created', e => { exitingRoom = false; room = e.code; roomPhase = 'lobby'; voiceAutoAttempted = false; $('exitRoom').classList.remove('hidden'); $('code').textContent = room; });
    socket.on('room:joined', e => { exitingRoom = false; room = e.code; roomPhase = 'lobby'; voiceAutoAttempted = false; $('exitRoom').classList.remove('hidden'); $('code').textContent = room; });
    socket.on('room:update', data => {
      if (exitingRoom) return;
      room = data.code; roomPhase = data.phase; phaseEndsAt = data.phaseEndsAt || null; isHost = data.hostId === uid;
      $('exitRoom').classList.remove('hidden');
      requestVoiceConnection();
      syncMicForPhase();
      $('code').textContent = data.code; $('count').textContent = '(' + data.players.filter(p => p.connected).length + '/12 online)';
      const seats = Array.from({length:12}, (_, index) => {
        const p = data.players.filter(player => player.connected)[index];
        const li = document.createElement('li');
        li.dataset.seat = String(index + 1);
        const avatar = document.createElement('span'); avatar.className = 'seat-avatar';
        if (p && typeof p.photoURL === 'string' && /^https:\/\//i.test(p.photoURL)) {
          const photo = document.createElement('img');
          photo.src = p.photoURL;
          photo.alt = '';
          photo.referrerPolicy = 'no-referrer';
          photo.loading = 'lazy';
          photo.onerror = () => { photo.remove(); avatar.textContent = (p.name || 'P').trim().slice(0,1).toUpperCase(); };
          avatar.append(photo);
        } else {
          avatar.textContent = p ? (p.name || 'P').trim().slice(0,1).toUpperCase() : '+';
        }
        const name = document.createElement('span'); name.className = 'seat-name';
        name.textContent = p ? p.name + (p.uid === data.hostId ? ' ★' : '') : 'Empty seat';
        li.append(avatar,name);
        return li;
      });
      $('players').replaceChildren(...seats);
      $('start').classList.toggle('hidden', !isHost || data.phase !== 'lobby');
      $('roomHint').textContent = data.phase === 'lobby' ? 'Waiting for the host to start… At least 3 players are needed.' : 'Game in progress';
      if (data.phase === 'lobby') { show('room'); $('roomHint').textContent = isHost ? 'Invite friends. You can start when at least 3 players are online.' : 'Waiting for the host to start. At least 3 players are needed.'; }
      if (data.phase === 'clues') { show('game'); $('phaseLabel').textContent='CLUE ROUND'; $('beginVoting').classList.toggle('hidden', !isHost); $('clueBox').classList.toggle('hidden', hasClue); }
      if (data.phase === 'result') { show('game'); $('phaseLabel').textContent='ROUND RESULT'; $('nextRound').classList.toggle('hidden', !isHost); }
      if (data.phase === 'voting') {
        show('game'); $('phaseLabel').textContent='VOTING'; $('voteBox').classList.remove('hidden');
        const choices = data.players.filter(p => p.uid !== uid && p.connected);
        $('voteChoices').replaceChildren(...choices.map(p => {
          const button = document.createElement('button'); button.textContent = p.name;
          button.disabled = hasVoted; button.addEventListener('click', () => send('vote:submit', {target:p.uid}));
          return button;
        }));
      }
    });
    socket.on('game:role', data => {
      myRole = data; hasClue=false; hasVoted=false;
      $('roleTitle').textContent = data.role === 'spy' ? 'You are the Spy' : 'You are not the Spy';
      $('secret').textContent = data.word || 'You have no secret word';
      $('roleHelp').textContent = data.role === 'spy' ? 'Blend in, listen carefully and use your one secret-word guess if you are confident.' : 'Give a clue that helps your team without saying the secret word.';
      $('spyGuessBox').classList.toggle('hidden', data.role !== 'spy');
      $('spyGuessStatus').textContent = '';
      $('spyGuess').value = '';
      $('sendSpyGuess').disabled = false;
      $('clueBox').classList.remove('hidden'); $('clues').replaceChildren();
      $('beginVoting').classList.add('hidden'); $('voteBox').classList.add('hidden'); $('resultBox').classList.add('hidden'); $('nextRound').classList.add('hidden');
      show('game');
    });
    socket.on('game:restore', data => {
      roomPhase = data.phase;
      hasClue = !!data.hasClue;
      hasVoted = !!data.hasVoted;
      $('clues').replaceChildren(...data.clues.map(item => {
        const li = document.createElement('li');
        const name = document.createElement('strong');
        name.textContent = item.name;
        const clue = document.createElement('span');
        clue.textContent = item.clue;
        li.append(name, clue);
        return li;
      }));
      if (data.phase === 'clues') {
        $('clueBox').classList.toggle('hidden', hasClue);
      }
      if (data.phase === 'voting') {
        $('voteBox').classList.remove('hidden');
        $('voteChoices').querySelectorAll('button').forEach(button => { button.disabled = hasVoted; });
        $('voteWait')?.remove();
        if (hasVoted) {
          const message = document.createElement('p');
          message.id = 'voteWait';
          message.textContent = 'Your vote was already recorded. Waiting for everyone else…';
          $('voteBox').append(message);
        }
      }
    });
    socket.on('spy:guess:result', data => {
      $('spyGuessStatus').textContent = data.message || (data.correct ? 'Correct!' : 'Try again later.');
      if (!data.correct) { $('spyGuess').value = ''; $('sendSpyGuess').disabled = true; $('spyGuessStatus').textContent += ' Your one guess has been used.'; }
    });
    socket.on('clue:accepted', () => { hasClue=true; $('clueBox').classList.add('hidden'); $('clue').value=''; });
    socket.on('clue:posted', data => { const li=document.createElement('li'); const name=document.createElement('strong'); name.textContent=data.name; const clue=document.createElement('span'); clue.textContent=data.clue; li.append(name,clue); $('clues').append(li); });
    socket.on('clue:allSubmitted', () => { $('roleHelp').textContent='Everyone has submitted a clue. The host can start voting.'; });
    socket.on('vote:received', () => {
      hasVoted = true;
      // Keep the choices in the DOM so a server-side reset (for example,
      // when the selected player exits) can let this voter choose again.
      $('voteChoices').querySelectorAll('button').forEach(button => { button.disabled = true; });
      $('voteWait')?.remove();
      const message = document.createElement('p');
      message.id = 'voteWait';
      message.textContent = 'Your vote has been recorded. Waiting for everyone else…';
      $('voteBox').append(message);
    });
    socket.on('vote:reset', () => {
      hasVoted = false;
      $('voteWait')?.remove();
      if (roomPhase === 'voting') {
        $('voteBox').classList.remove('hidden');
        $('voteChoices').querySelectorAll('button').forEach(button => { button.disabled = false; });
      }
    });
    socket.on('game:result', data => {
      $('voteBox').classList.add('hidden'); $('resultBox').classList.remove('hidden');
      $('resultBox').innerHTML='';
      const box=document.createElement('div'); box.className='result';
      const title=document.createElement('h3'); title.textContent=data.spyGuessed?'Spy guessed the word!':(data.tied?'The vote is tied':(data.caught?'Spy found!':'The spy escaped!'));
      const detail=document.createElement('p'); detail.textContent='The spy was '+data.spyName+'. Secret word: '+data.word+'.';
      box.append(title,detail); $('resultBox').append(box);
      $('nextRound').classList.toggle('hidden', !isHost);
    });
  }
  setInterval(() => {
    const el = $('phaseTimer');
    if (!el) return;
    if (!phaseEndsAt || !['clues','voting'].includes(roomPhase)) { el.textContent = ''; return; }
    const seconds = Math.max(0, Math.ceil((phaseEndsAt - Date.now()) / 1000));
    el.textContent = (roomPhase === 'clues' ? 'Discussion ' : 'Voting ') + Math.floor(seconds / 60) + ':' + String(seconds % 60).padStart(2, '0');
  }, 250);
  window.yunaGameReady = true;
  window.onYunaIdentityToken = token => { if (typeof token === 'string' && token.length > 40) connect(token); };
  $('rulesButton').addEventListener('click', () => show('rules'));
  $('rulesBack').addEventListener('click', () => show(room ? 'room' : 'lobby'));
  $('charactersTab').addEventListener('click', () => {
    $('charactersRules').classList.remove('hidden');
    $('wordlessRules').classList.add('hidden');
    $('charactersTab').classList.add('active');
    $('wordlessTab').classList.remove('active');
  });
  $('wordlessTab').addEventListener('click', () => {
    $('charactersRules').classList.add('hidden');
    $('wordlessRules').classList.remove('hidden');
    $('wordlessTab').classList.add('active');
    $('charactersTab').classList.remove('active');
  });
  $('inviteButton').addEventListener('click', async () => {
    const inviteText = 'Join my Who\'s the Spy room on Yuna: ' + (room || '');
    try {
      if (navigator.share) await navigator.share({title:"Who's the Spy",text:inviteText});
      else if (navigator.clipboard) { await navigator.clipboard.writeText(inviteText); $('inviteButton').textContent='Copied!'; }
    } catch (_) {}
  });
  $('chatForm').addEventListener('submit', event => {
    event.preventDefault();
    const message = $('chatInput').value.trim();
    if (!message) return;
    send('chat:send', {message});
    $('chatInput').value = '';
  });
  $('voiceJoin').addEventListener('click', toggleVoice);
  $('exitRoom').addEventListener('click', exitRoom);
  $('voiceMute').addEventListener('click', async () => { if (!localAudioTrack || roomPhase === 'voting') return; userMuted = !userMuted; syncMicForPhase(); });
  $('create').addEventListener('click', () => { error(''); send('room:create', {name: window.yunaDisplayName || 'Player'}); });
  $('join').addEventListener('click', () => { error(''); send('room:join', {code:$('roomCode').value, name:window.yunaDisplayName || 'Player'}); });
  $('roomCode').addEventListener('input', e => e.target.value=e.target.value.toUpperCase().replace(/[^A-Z0-9]/g,'').slice(0,5));
  $('copy').addEventListener('click', async () => { try { await navigator.clipboard.writeText(room); $('copy').textContent='Copied'; } catch (_) { $('copy').textContent=room; } });
  $('start').addEventListener('click', () => send('game:start'));
  $('sendClue').addEventListener('click', () => { const clue=$('clue').value.trim(); if (clue) send('clue:submit',{clue}); else error('Write a clue first.'); });
  $('sendSpyGuess').addEventListener('click', () => {
    const word = $('spyGuess').value.trim();
    if (!word) { $('spyGuessStatus').textContent = 'Enter your guess first.'; return; }
    send('spy:guess', {word});
  });
  $('beginVoting').addEventListener('click', () => send('game:beginVoting'));
  $('nextRound').addEventListener('click', () => { hasClue=false; hasVoted=false; send('game:nextRound'); });
  window.addEventListener('pagehide', () => { if (localAudioTrack) localAudioTrack.close(); if (agoraClient) agoraClient.leave(); });
  // The Firebase token is supplied only through the trusted native bridge; never put it in a URL or local storage.
})();
