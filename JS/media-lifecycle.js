(function () {
  var entries = {};
  var activeKey = null;
  var revision = 0;
  var suspended = false;

  function release(key) {
    var entry = entries[key];
    if (!entry || !entry.element) return;
    try { entry.element.pause(); } catch (e) {}
    if (entry.cleanup) {
      try { entry.cleanup(); } catch (e) {}
    }
    entry.element.removeAttribute('src');
    entry.element.load();
  }

  function stopOthers(key) {
    Object.keys(entries).forEach(function (otherKey) {
      if (otherKey !== key) release(otherKey);
    });
  }

  function stop(key) {
    if (key) {
      release(key);
      if (activeKey === key) activeKey = null;
    } else {
      Object.keys(entries).forEach(release);
      activeKey = null;
    }
    revision++;
  }

  function suspend() {
    suspended = true;
    stop();
  }

  function resume() {
    suspended = false;
  }

  window.MediaLifecycle = {
    register: function (key, element, cleanup) {
      if (!element) return;
      entries[key] = { element: element, cleanup: cleanup || null };
      element.addEventListener('play', function () {
        if (suspended) {
          stop(key);
          return;
        }
        stopOthers(key);
        activeKey = key;
      });
    },
    begin: function (key) {
      if (suspended || !entries[key]) return null;
      stopOthers(key);
      activeKey = key;
      revision++;
      return revision;
    },
    isCurrent: function (key, token) {
      return !suspended && activeKey === key && revision === token;
    },
    stop: stop,
    suspend: suspend,
    resume: resume
  };

  document.addEventListener('visibilitychange', function () {
    if (document.hidden) suspend();
    else resume();
  });
  window.addEventListener('pagehide', suspend);
  window.addEventListener('pageshow', resume);
  window.addEventListener('muslim:app-background', suspend);
  window.addEventListener('muslim:app-foreground', resume);
})();
