// /cs: 사진 미리보기, /api/v1/cs 로 전송(예전 화면과 같은 multipart 형식). JS가 없으면 폼이 /cs 로 제출된다.
(function () {
  var form = document.getElementById('cs-form');
  if (!form) return;

  var MAX_ALLOWED_SIZE = 30 * 1024 * 1024;
  var fileInput = document.getElementById('image');
  var fileButton = document.getElementById('file-button');
  var list = document.getElementById('preview-list');
  var submit = document.getElementById('cs-submit');
  var status = document.getElementById('cs-status-js');
  var file = null;
  var previewEl = null;

  function say(text, isError) {
    // 서버가 그려 둔 결과 문구는 지운다
    ['cs-status', 'cs-status-error'].forEach(function (id) {
      var el = document.getElementById(id);
      if (el) el.hidden = true;
    });
    status.textContent = text;
    status.classList.toggle('error', !!isError);
    status.hidden = false;
  }

  function clearPreview() {
    file = null;
    fileInput.value = '';
    if (previewEl) { previewEl.remove(); previewEl = null; }
  }

  fileButton.addEventListener('click', function () { fileInput.click(); });

  fileInput.addEventListener('change', function () {
    var picked = fileInput.files && fileInput.files[0];
    if (!picked) return;
    if (picked.size >= MAX_ALLOWED_SIZE) {
      fileInput.value = '';
      say('이미지 사이즈는 최대 30MB까지만 가능합니다!', true);
      return;
    }
    clearPreview();
    file = picked;
    previewEl = document.createElement('div');
    previewEl.className = 'preview-img';
    var img = document.createElement('img');
    img.alt = '';
    img.src = URL.createObjectURL(picked);
    var close = document.createElement('button');
    close.type = 'button';
    close.className = 'close-icon';
    close.setAttribute('aria-label', '닫기');
    close.textContent = '×';
    close.addEventListener('click', clearPreview);
    previewEl.appendChild(img);
    previewEl.appendChild(close);
    list.appendChild(previewEl);
    // 파일은 아래에서 직접 붙이므로 input 값은 비워 둔다(같은 파일을 다시 고를 수 있게)
    fileInput.value = '';
  });

  form.addEventListener('submit', function (e) {
    e.preventDefault();
    var data = new FormData(form);
    var csRequest = {
      email: data.get('email'),
      cstype: data.get('cstype'),
      content: data.get('content')
    };
    var body = new FormData();
    body.append('csRequest', new Blob([JSON.stringify(csRequest)], { type: 'application/json' }));
    if (file) body.append('image', file);

    submit.disabled = true;
    submit.textContent = 'LOADING';
    say('문의내역 등록 중입니다.', false);

    fetch('/api/v1/cs', { method: 'POST', body: body })
      .then(function (res) {
        if (!res.ok) throw new Error('status ' + res.status);
        say('문의 내역 등록이 완료되었습니다!', false);
        clearPreview();
        form.reset();
      })
      .catch(function () {
        say('알 수 없는 에러가 발생했습니다. 새로고침이나 다시 시도해주세요.', true);
      })
      .then(function () {
        submit.disabled = false;
        submit.textContent = '제출';
      });
  });
})();
