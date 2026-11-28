// Просит подтвердить удаление задачи в календаре и в форме редактирования. При отмене останавливает отправку формы.

document.querySelectorAll(".task-delete-form").forEach((form) => {
    form.addEventListener("submit", (event) => {
        if (!window.confirm("Удалить эту задачу?")) {
            event.preventDefault();
        }
    });
});
