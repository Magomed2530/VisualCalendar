document.querySelectorAll(".task-delete-form").forEach((form) => {
    form.addEventListener("submit", (event) => {
        if (!window.confirm("Удалить эту задачу?")) {
            event.preventDefault();
        }
    });
});
