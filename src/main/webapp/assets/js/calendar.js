
document.querySelectorAll(".task-delete-form").forEach((form) => {
    form.addEventListener("submit", (event) => {
        if (!window.confirm("Удалить эту задачу?")) {
            event.preventDefault();
        }
    });
});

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

const calendarBackground = document.querySelector(".calendar-background");
if (calendarBackground) {
    const color = calendarBackground.style.getPropertyValue("--calendar-background").trim();
    calendarBackground.style.setProperty("--calendar-background-text", contrastingTextColor(color));
}
