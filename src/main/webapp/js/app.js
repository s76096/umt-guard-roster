// Shared UI helpers: modals, confirmation prompts and auto-dismissing flash messages.
(function () {
  "use strict";

  function openModal(id) {
    var el = document.getElementById(id);
    if (el) {
      el.classList.add("open");
      var first = el.querySelector("input:not([type=hidden]), select, textarea, button");
      if (first) setTimeout(function () { first.focus(); }, 30);
    }
  }

  function closeModal(id) {
    var el = document.getElementById(id);
    if (el) el.classList.remove("open");
  }

  window.openModal = openModal;
  window.closeModal = closeModal;

  document.addEventListener("click", function (e) {
    var opener = e.target.closest("[data-open-modal]");
    if (opener) {
      e.preventDefault();
      openModal(opener.getAttribute("data-open-modal"));
      return;
    }
    var closer = e.target.closest("[data-close-modal]");
    if (closer) {
      e.preventDefault();
      closeModal(closer.getAttribute("data-close-modal"));
      return;
    }
    if (e.target.classList && e.target.classList.contains("modal")) {
      e.target.classList.remove("open");
    }
  });

  document.addEventListener("keydown", function (e) {
    if (e.key === "Escape") {
      var open = document.querySelector(".modal.open");
      if (open) open.classList.remove("open");
    }
  });

  document.addEventListener("submit", function (e) {
    var form = e.target;
    var message = form.getAttribute("data-confirm");
    if (message && !window.confirm(message)) {
      e.preventDefault();
    }
  });

  // Flash messages stay long enough to read but do not clutter the page forever.
  document.addEventListener("DOMContentLoaded", function () {
    var flashes = document.querySelectorAll(".flash");
    for (var i = 0; i < flashes.length; i++) {
      (function (el) {
        setTimeout(function () {
          el.style.transition = "opacity .4s";
          el.style.opacity = "0";
          setTimeout(function () { el.remove(); }, 450);
        }, 8000);
      })(flashes[i]);
    }
  });
})();
