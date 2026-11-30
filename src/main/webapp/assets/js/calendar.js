// Просит подтвердить удаление задачи в календаре и в форме редактирования. При отмене останавливает отправку формы.

document.querySelectorAll(".task-delete-form").forEach((form) => {
    // Проверяем подтверждение перед отправкой, в том числе если кнопку нажали с клавиатуры.
    form.addEventListener("submit", (event) => {
        if (!window.confirm("Удалить эту задачу?")) {
            // При отмене браузер оставляет задачу на странице и не отправляет POST.
            event.preventDefault();
        }
    });
});

// Выбираем чёрный или белый текст по яркости заливки.
function contrastingTextColor(color) {
    if (!/^#[0-9a-f]{6}$/i.test(color)) {
        return "#000";
    }

    const [red, green, blue] = color.slice(1).match(/../g).map((hex) => {
        const channel = Number.parseInt(hex, 16) / 255;
        return channel <= 0.04045 ? channel / 12.92 : ((channel + 0.055) / 1.055) ** 2.4;
    });

    const luminance = 0.2126 * red + 0.7152 * green + 0.0722 * blue;
    return luminance >= 0.18 ? "#000" : "#fff";
}

document.querySelectorAll(".calendar-task").forEach((card) => {
    const color = card.style.getPropertyValue("--task-color").trim();
    card.style.setProperty("--task-text-color", contrastingTextColor(color));
});

// Заголовок и список задач должны оставаться читаемыми на выбранном фоне.
const calendarBackground = document.querySelector(".calendar-background");
if (calendarBackground) {
    const color = calendarBackground.style.getPropertyValue("--calendar-background").trim();
    calendarBackground.style.setProperty("--calendar-background-text", contrastingTextColor(color));
}
