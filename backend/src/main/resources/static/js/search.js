// /search: 필터 모달, 지역 선택, 기계 이름 자동완성. JS가 없어도 폼 제출로 검색된다.
(function () {
  var form = document.getElementById('search-form');
  if (!form) return;

  /* ---------- 필터 모달 ---------- */
  var modal = document.getElementById('filter-modal');
  var chips = document.getElementById('filter-chips');
  var tabBox = document.getElementById('tab-box');
  var panels = form.querySelectorAll('.filter-panel');
  var resetName = document.getElementById('reset-name');
  var resetButton = document.getElementById('filter-reset');
  var activeTab = 'city';

  function showTab(tab) {
    activeTab = tab;
    panels.forEach(function (p) { p.classList.toggle('active', p.dataset.panel === tab); });
    tabBox.querySelectorAll('button').forEach(function (b) { b.classList.toggle('active-tab', b.dataset.tab === tab); });
    var panel = form.querySelector('.filter-panel[data-panel="' + tab + '"]');
    resetName.textContent = panel.dataset.name;
  }

  function openModal(tab) {
    showTab(tab);
    modal.classList.add('open');
    document.body.classList.add('modal-open');
  }

  function closeModal() {
    modal.classList.remove('open');
    document.body.classList.remove('modal-open');
  }

  chips.addEventListener('click', function (e) {
    var chip = e.target.closest('.chip');
    if (chip) openModal(chip.dataset.tab);
  });
  tabBox.addEventListener('click', function (e) {
    var b = e.target.closest('button');
    if (b) showTab(b.dataset.tab);
  });
  document.getElementById('modal-close').addEventListener('click', closeModal);
  modal.addEventListener('click', function (e) { if (e.target === modal) closeModal(); });
  document.addEventListener('keydown', function (e) { if (e.key === 'Escape') closeModal(); });

  resetButton.addEventListener('click', function () {
    var panel = form.querySelector('.filter-panel[data-panel="' + activeTab + '"]');
    panel.querySelectorAll('input[type=checkbox]').forEach(function (i) { i.checked = false; });
    if (activeTab === 'city') {
      var all = form.querySelector('input[name=city1][value=""]');
      all.checked = true;
      form.querySelectorAll('input[name=city2]').forEach(function (i) { i.checked = false; });
      syncCity();
    }
    syncChecks();
  });

  /* ---------- 지역: 선택한 시/도의 상세 지역만 보여 준다 ---------- */
  var hint = document.getElementById('city2-hint');
  function syncCity() {
    var picked = form.querySelector('input[name=city1]:checked');
    var city = picked ? picked.value : '';
    form.querySelectorAll('.gu-list').forEach(function (list) {
      list.classList.toggle('active', list.dataset.city === city);
    });
    hint.classList.toggle('hidden', city !== '');
    // 다른 시/도 쪽에 남은 상세 지역 선택은 지운다
    form.querySelectorAll('.gu-list:not(.active) input[name=city2]').forEach(function (i) { i.checked = false; });
    var activeList = form.querySelector('.gu-list.active');
    if (activeList && !activeList.querySelector('input[name=city2]:checked')) {
      activeList.querySelector('input[name=city2][value=""]').checked = true;
    }
  }
  form.querySelectorAll('input[name=city1]').forEach(function (i) { i.addEventListener('change', syncCity); });

  function syncChecks() {
    form.querySelectorAll('.checkbox').forEach(function (label) {
      label.classList.toggle('active', label.querySelector('input').checked);
    });
  }
  form.querySelectorAll('.checkbox input').forEach(function (i) { i.addEventListener('change', syncChecks); });

  /* ---------- 자동완성: /api/v1/suggest (가게 -> /store/{id}, 기계 -> /search?machine={id}) ---------- */
  var input = document.getElementById('q');
  var box = document.getElementById('suggest');
  var timer = null;
  var seq = 0;

  function hideSuggest() { box.hidden = true; box.textContent = ''; }

  function render(items) {
    box.textContent = '';
    items.forEach(function (it) {
      var item = document.createElement('a');
      item.className = 'suggest-item';
      item.href = it.type === 'store' ? '/store/' + encodeURIComponent(it.id) : '/search?machine=' + encodeURIComponent(it.id);
      item.textContent = it.label; // textContent: 이름에 HTML이 있어도 문자로만 들어간다
      if (it.sub) {
        var sub = document.createElement('small');
        sub.className = 'suggest-sub';
        sub.textContent = it.sub;
        item.appendChild(sub);
      }
      box.appendChild(item);
    });
    box.hidden = items.length === 0;
  }

  input.addEventListener('input', function () {
    clearTimeout(timer);
    var value = input.value.trim();
    if (!value) { hideSuggest(); return; }
    timer = setTimeout(function () {
      var mine = ++seq;
      fetch('/api/v1/suggest?q=' + encodeURIComponent(value))
        .then(function (res) { return res.ok ? res.json() : null; })
        .then(function (json) {
          if (mine !== seq || !Array.isArray(json)) return;
          render(json);
        })
        .catch(function () { hideSuggest(); });
    }, 200);
  });
  document.addEventListener('click', function (e) {
    if (!box.contains(e.target) && e.target !== input) hideSuggest();
  });

  /* ---------- 내 주변: 브라우저 위치 -> sort=near&lat=&lng= (나머지 조건은 그대로) ---------- */
  var near = document.getElementById('near-me');
  if (near && navigator.geolocation) {
    near.hidden = false;
    near.addEventListener('click', function () {
      navigator.geolocation.getCurrentPosition(function (pos) {
        var data = new FormData(form);
        var params = new URLSearchParams();
        data.forEach(function (v, k) {
          if (v !== '' && k !== 'sort' && k !== 'lat' && k !== 'lng' && k !== 'page') params.append(k, v);
        });
        params.set('sort', 'near');
        params.set('lat', pos.coords.latitude.toFixed(6));
        params.set('lng', pos.coords.longitude.toFixed(6));
        window.location.href = '/search?' + params.toString();
      }, function () { /* 위치를 못 받으면 아무것도 하지 않는다 */ }, { timeout: 8000, maximumAge: 60000 });
    });
  }

  showTab('city');
})();
