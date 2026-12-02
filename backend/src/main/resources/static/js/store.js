// /store/{id}: 기계 카테고리 필터, 공유 버튼
(function () {
  var tags = document.getElementById('tag-list');
  var list = document.getElementById('machine-list');
  var emptyFilter = document.getElementById('machine-empty-filter');
  if (tags && list) {
    tags.addEventListener('click', function (e) {
      var tag = e.target.closest('.tag');
      if (!tag) return;
      tags.querySelectorAll('.tag').forEach(function (t) { t.classList.toggle('selected', t === tag); });
      var category = tag.dataset.category;
      var shown = 0;
      list.querySelectorAll('.machine-card').forEach(function (card) {
        var visible = category === 'ALL' || card.dataset.category === category;
        card.hidden = !visible;
        if (visible) shown++;
      });
      if (emptyFilter) emptyFilter.hidden = shown !== 0 || list.querySelectorAll('.machine-card').length === 0;
    });
  }

  var share = document.getElementById('share-button');
  if (share) {
    if (!navigator.share) {
      share.hidden = true;
    } else {
      share.addEventListener('click', function () {
        navigator.share({ url: window.location.pathname }).catch(function () {});
      });
    }
  }
})();
