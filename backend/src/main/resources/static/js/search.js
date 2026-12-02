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

  /* ---------- 자동완성: /api/v1/machine/search ---------- */
  var input = document.getElementById('q');
  var box = document.getElementById('suggest');
  var timer = null;
  var seq = 0;

  function hideSuggest() { box.hidden = true; box.textContent = ''; }

  function render(names) {
    box.textContent = '';
    names.forEach(function (name) {
      var item = document.createElement('button');
      item.type = 'button';
      item.className = 'suggest-item';
      item.textContent = name; // textContent: 이름에 HTML이 있어도 문자로만 들어간다
      item.addEventListener('click', function () {
        input.value = name;
        form.submit();
      });
      box.appendChild(item);
    });
    box.hidden = names.length === 0;
  }

  input.addEventListener('input', function () {
    clearTimeout(timer);
    var value = input.value.trim();
    if (!value) { hideSuggest(); return; }
    timer = setTimeout(function () {
      var mine = ++seq;
      fetch('/api/v1/machine/search?machineName=' + encodeURIComponent(value))
        .then(function (res) { return res.ok ? res.json() : null; })
        .then(function (json) {
          if (mine !== seq || !json || !Array.isArray(json.data)) return;
          render(json.data);
        })
        .catch(function () { hideSuggest(); });
    }, 300);
  });
  document.addEventListener('click', function (e) {
    if (!box.contains(e.target) && e.target !== input) hideSuggest();
  });

  showTab('city');
})();
