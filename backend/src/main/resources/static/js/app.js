// 공통: 상단 메뉴 열고 닫기
(function () {
  var button = document.getElementById('menu-button');
  var navbar = document.getElementById('navbar');
  if (!button || !navbar) return;

  function setOpen(open) {
    navbar.classList.toggle('active', open);
    button.setAttribute('aria-expanded', open ? 'true' : 'false');
  }

  button.addEventListener('click', function () {
    setOpen(!navbar.classList.contains('active'));
  });

  navbar.addEventListener('click', function (e) {
    if (e.target.closest('a')) setOpen(false);
  });

  window.addEventListener('scroll', function () {
    if (navbar.classList.contains('active') && window.scrollY > 60) setOpen(false);
  }, { passive: true });
})();
