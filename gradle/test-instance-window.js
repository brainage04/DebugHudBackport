// KWin script loaded by gradle/test-instances.gradle for one test instance. Gradle replaces
// __PID__ and __SLOT__ before loading it. It takes the instance's window out of full screen and
// places it in its quarter of the screen's work area (top-left, bottom-left, top-right or bottom-right),
// now if the window exists and otherwise as soon as it opens. Gradle unloads it when the game exits.
const pid = __PID__;
const slot = "__SLOT__";
// 1.16.1 recentres and resizes its window after creating it, so the window is put back when the
// game moves it, a bounded number of times and never while the user drags or resizes it.
const maxCorrections = 20;

function target(window) {
    const area = workspace.clientArea(KWin.MaximizeArea, window);
    const halfWidth = Math.floor(area.width / 2);
    const halfHeight = Math.floor(area.height / 2);
    const left = slot.endsWith("left");
    const top = slot.startsWith("top");
    return {
        x: left ? area.x : area.x + halfWidth,
        y: top ? area.y : area.y + halfHeight,
        width: left ? halfWidth : area.width - halfWidth,
        height: top ? halfHeight : area.height - halfHeight,
    };
}

function place(window) {
    window.fullScreen = false;
    window.setMaximize(false, false);
    const wanted = target(window);
    const current = window.frameGeometry;
    if (current.x !== wanted.x || current.y !== wanted.y || current.width !== wanted.width || current.height !== wanted.height) {
        window.frameGeometry = wanted;
    }
}

function manage(window) {
    if (window.pid !== pid || !window.normalWindow) {
        return;
    }
    let corrections = 0;
    place(window);
    window.frameGeometryChanged.connect(function () {
        if (corrections < maxCorrections && !window.move && !window.resize) {
            corrections++;
            place(window);
        }
    });
}

workspace.windowList().forEach(manage);
workspace.windowAdded.connect(manage);
