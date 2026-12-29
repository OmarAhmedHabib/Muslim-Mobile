/* =========================================================
   LIVE TV (API-driven, explicit playback only)
========================================================= */
(function () {
  var video = document.getElementById('NQR-video');
  if (!video) return;
  var cover = document.getElementById('NQR-cover');
  var bigPlay = document.getElementById('NQR-big-play');
  var loading = document.getElementById('NQR-loading');
  var title = document.getElementById('NQR-title');
  var coverTitle = document.getElementById('NQR-cover-title');
  var currentName = document.getElementById('NQR-current-name');
  var status = document.getElementById('NQR-status');
  var chipsWrap = document.querySelector('.tv-chips');
  var hls = null, retryTimer = null, currentURL = '';
  var selectedURL = '', selectedName = '', playbackToken = null, generation = 0;

  function setStatus(text) { if (status) status.textContent = text; }
  function showLoading() { if (loading) loading.classList.add('show'); }
  function hideLoading() { if (loading) loading.classList.remove('show'); }

  function destroyHLS() {
    if (retryTimer) {
      window.clearTimeout(retryTimer);
      retryTimer = null;
    }
    if (hls) {
      try { hls.destroy(); } catch (e) {}
      hls = null;
    }
  }

  function releaseStream() {
    generation++;
    destroyHLS();
    currentURL = '';
    playbackToken = null;
    hideLoading();
    if (bigPlay) bigPlay.classList.remove('hide');
    if (cover) {
      cover.style.opacity = '1';
      cover.style.pointerEvents = '';
    }
  }

  function clearVideoSource() {
    try { video.pause(); } catch (e) {}
    video.removeAttribute('src');
    video.load();
  }

  if (window.MediaLifecycle) {
    window.MediaLifecycle.register('live-tv', video, releaseStream);
  }

  function selectChannel(url, name) {
    if (window.MediaLifecycle) window.MediaLifecycle.stop('live-tv');
    else {
      releaseStream();
      clearVideoSource();
    }
    selectedURL = url;
    selectedName = name;
    if (title) title.textContent = 'البث المباشر لـ ' + name;
    if (coverTitle) coverTitle.textContent = name;
    if (currentName) currentName.textContent = name;
    setStatus('جاهز للتشغيل');
    hideLoading();
    if (cover) {
      cover.style.opacity = '1';
      cover.style.pointerEvents = '';
    }
    if (bigPlay) bigPlay.classList.remove('hide');
  }

  function playChannel(url, name) {
    if (!url) return;
    if (video.paused && currentURL === url && playbackToken !== null &&
        window.MediaLifecycle && window.MediaLifecycle.isCurrent('live-tv', playbackToken)) {
      showLoading();
      video.play().catch(function () {});
      return;
    }

    var token = window.MediaLifecycle ? window.MediaLifecycle.begin('live-tv') : ++generation;
    if (window.MediaLifecycle && token === null) return;
    generation++;
    var request = generation;
    playbackToken = token;
    currentURL = url;
    selectedURL = url;
    selectedName = name;
    if (title) title.textContent = 'البث المباشر لـ ' + name;
    if (coverTitle) coverTitle.textContent = name;
    if (currentName) currentName.textContent = name;
    setStatus('جاري الاتصال...');
    showLoading();
    destroyHLS();
    clearVideoSource();

    function isCurrentRequest() {
      return request === generation && currentURL === url &&
        (!window.MediaLifecycle || window.MediaLifecycle.isCurrent('live-tv', token));
    }

    if (video.canPlayType('application/vnd.apple.mpegurl')) {
      video.src = url;
      video.load();
      if (isCurrentRequest()) video.play().catch(function () {});
      return;
    }

    if (window.Hls && window.Hls.isSupported()) {
      hls = new window.Hls({ enableWorker: true, lowLatencyMode: true });
      hls.loadSource(url);
      hls.attachMedia(video);
      hls.on(window.Hls.Events.MANIFEST_PARSED, function () {
        if (!isCurrentRequest()) return;
        setStatus('تم التحميل');
        hideLoading();
        video.play().catch(function () {});
      });
      hls.on(window.Hls.Events.ERROR, function (event, data) {
        if (!isCurrentRequest() || !data.fatal) return;
        setStatus('مشكلة في الاتصال...');
        if (data.type === window.Hls.ErrorTypes.NETWORK_ERROR) {
          retryTimer = window.setTimeout(function () {
            retryTimer = null;
            if (isCurrentRequest() && hls) hls.startLoad();
          }, 2000);
        } else if (data.type === window.Hls.ErrorTypes.MEDIA_ERROR) {
          try { hls.recoverMediaError(); } catch (e) {}
        } else {
          destroyHLS();
          setStatus('تعذر التشغيل');
          hideLoading();
        }
      });
      return;
    }

    hideLoading();
    setStatus('المتصفح لا يدعم HLS');
  }

  function buildChips(list) {
    if (!chipsWrap) return;
    chipsWrap.innerHTML = '';
    list.forEach(function (item, i) {
      var btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'tv-chip d-inline-flex align-center justify-center gap-2' + (i === 0 ? ' active' : '');
      btn.dataset.url = item.url;
      btn.dataset.name = item.name;
      btn.innerHTML = '<span class="dot"></span><span>' + item.name + '</span>';
      btn.addEventListener('click', function () {
        chipsWrap.querySelectorAll('.tv-chip').forEach(function (chip) { chip.classList.remove('active'); });
        btn.classList.add('active');
        selectChannel(item.url, item.name);
      });
      chipsWrap.appendChild(btn);
    });
    if (list[0]) selectChannel(list[0].url, list[0].name);
  }

  fetch('https://mp3quran.net/api/v3/live-tv?language=ar')
    .then(function (response) { return response.json(); })
    .then(function (data) {
      if (data && data.livetv && data.livetv.length) buildChips(data.livetv);
      else fallback();
    })
    .catch(fallback);

  function fallback() {
    buildChips([
      { name: 'قناة القرآن الكريم', url: 'https://win.holol.com/live/quran/playlist.m3u8' },
      { name: 'قناة السنة النبوية', url: 'https://win.holol.com/live/sunnah/playlist.m3u8' }
    ]);
  }

  if (bigPlay) {
    bigPlay.addEventListener('click', function () {
      if (video.paused) playChannel(selectedURL, selectedName);
      else video.pause();
    });
  }
  video.addEventListener('playing', function () {
    hideLoading();
    if (cover) {
      cover.style.opacity = '0';
      cover.style.pointerEvents = 'none';
    }
    if (bigPlay) bigPlay.classList.add('hide');
    setStatus('يعمل الآن');
  });
  video.addEventListener('pause', function () {
    if (bigPlay) bigPlay.classList.remove('hide');
  });
  video.addEventListener('waiting', showLoading);
  video.addEventListener('canplay', hideLoading);
  video.addEventListener('error', function () {
    hideLoading();
    setStatus('تعذر التشغيل');
  });
})();
