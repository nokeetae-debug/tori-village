// 토리 마을 웹사이트용 연결 장치
// 게임은 claude.ai에서 쓰던 claude.use("db" | "room" | "user" | "downloads")를 그대로 불러요.
// 여기서는 그 기능을 Firebase(구글 클라우드)로 대신해 줘요.
// 카카오톡 안 브라우저로 열리면 휴대폰 기본 브라우저(사파리·크롬)로 옮겨 가요.
// 거기서는 공유 창이 열리거든요. 한 번만 시도해요.
(function () {
  try {
    if (/KAKAOTALK/i.test(navigator.userAgent) && !sessionStorage.getItem('tori-out')) {
      sessionStorage.setItem('tori-out', '1');
      addEventListener('load', () => setTimeout(() => { location.href = 'kakaotalk://web/openExternal?url=' + encodeURIComponent(location.href); }, 300));
    }
  } catch (e) {}
})();

(function () {
  const cfg = window.TORI_FIREBASE;
  let ready = null, offset = 0;
  const clean = v => JSON.parse(JSON.stringify(v === undefined ? null : v));

  function boot() {
    if (ready) return ready;
    ready = new Promise(res => {
      if (!cfg || !cfg.apiKey || !window.firebase) { res(null); return; }
      try {
        firebase.initializeApp(cfg);
        const auth = firebase.auth(), rtdb = firebase.database();
        rtdb.ref('.info/serverTimeOffset').on('value', s => { offset = s.val() || 0; });
        const timer = setTimeout(() => res(null), 15000);
        auth.onAuthStateChanged(u => { if (u) { clearTimeout(timer); res({ auth, rtdb, uid: u.uid }); } });
        auth.signInAnonymously().catch(() => { clearTimeout(timer); res(null); });
      } catch (e) { res(null); }
    });
    return ready;
  }

  function makeDb(fb) {
    return {
      collection(name) {
        const ref = fb.rtdb.ref(name);
        return {
          onSnapshot(cb, err) {
            const h = s => {
              const docs = [];
              s.forEach(ch => { const v = ch.val(); docs.push({ id: ch.key, exists: true, data: () => v }); });
              cb({ docs, metadata: { fromCache: false } });
            };
            ref.on('value', h, e => err && err(e));
            return () => ref.off('value', h);
          },
        };
      },
      doc(path) {
        const ref = fb.rtdb.ref(path);
        return {
          get: async () => { const s = await ref.get(); const v = s.val(); return { id: s.key, exists: v !== null, data: () => v }; },
          set: v => ref.set(clean(v)),
          update: v => ref.update(clean(v)),
          delete: () => ref.remove(),
        };
      },
    };
  }

  function makeRoom(fb) {
    const me = fb.rtdb.ref('presence/' + fb.uid), connCbs = [];
    let lastP = null;
    const push = () => lastP ? me.set({ p: lastP, t: firebase.database.ServerValue.TIMESTAMP }) : Promise.resolve();
    fb.rtdb.ref('.info/connected').on('value', s => {
      const on = s.val() === true;
      if (on) { me.onDisconnect().remove(); push(); }
      connCbs.forEach(f => f(on));
    });
    setInterval(push, 30000);   // 가만히 있어도 "여기 있어요" 알리기
    addEventListener('pagehide', () => { me.remove(); });
    return {
      presence(p) { lastP = clean(p); return push(); },
      now() { return Date.now() + offset; },
      onPeers(cb, err) {
        fb.rtdb.ref('presence').on('value', s => {
          const now = Date.now() + offset, peers = [];
          s.forEach(ch => {
            const v = ch.val() || {};
            if (now - (Number(v.t) || 0) > 90000) return;   // 오래된 흔적은 빼요
            peers.push({ peer: ch.key, sameTab: ch.key === fb.uid, kind: 'viewer', presence: v.p });
          });
          cb({ peers });
        }, e => err && err(e));
      },
      onConnection(cb) { connCbs.push(cb); },
    };
  }

  const downloads = {
    async save({ filename, data }) {
      const a = document.createElement('a');
      a.href = URL.createObjectURL(data); a.download = filename || 'tori.png';
      document.body.appendChild(a); a.click(); a.remove();
      setTimeout(() => URL.revokeObjectURL(a.href), 10000);
    },
  };

  window.claude = {
    async use(name) {
      if (name === 'downloads') return downloads;
      const fb = await boot();
      if (!fb) return null;
      if (name === 'db') return makeDb(fb);
      if (name === 'room') return makeRoom(fb);
      if (name === 'user') return {
        id: async () => fb.uid,
        isOwner: async () => { try { return (await fb.rtdb.ref('admins/' + fb.uid).get()).exists(); } catch (e) { return false; } },
      };
      return null;
    },
  };

  // 관리자 등록용: 주소 뒤에 #myid 를 붙이면 내 번호를 보여줘요
  if (location.hash === '#myid') boot().then(fb => alert(fb ? '내 번호: ' + fb.uid : '아직 연결되지 않았어요'));

  // 친구 초대 버튼 (claude.ai의 공유 버튼 자리)
  addEventListener('DOMContentLoaded', () => {
    const slot = document.querySelector('claude-share');
    if (!slot) return;
    const bt = document.createElement('button');
    bt.className = 'hudBtn'; bt.textContent = '🔗 친구 초대';
    bt.onclick = async () => {
      const url = location.href.split('#')[0];
      try { if (navigator.share) { await navigator.share({ title: '토리 마을', text: '토리 마을에 놀러 와! 🎄', url }); return; } } catch (e) { if (e && e.name === 'AbortError') return; }
      try { await navigator.clipboard.writeText(url); bt.textContent = '✅ 링크 복사됨'; } catch (e) { prompt('이 링크를 친구에게 보내 주세요', url); }
      setTimeout(() => { bt.textContent = '🔗 친구 초대'; }, 2500);
    };
    slot.replaceWith(bt);
  });
})();
