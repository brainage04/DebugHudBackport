// KWin script loaded by gradle/test-instances.gradle for one test instance. Gradle replaces
// __PID__ and __SLOT__ before loading it. It takes the instance's window out of full screen and
// places it in its slot of the screen's work area (left half, top-right or bottom-right quarter),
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
    if (slot === "left") {
        return { x: area.x, y: area.y, width: halfWidth, height: area.height };
    }
    if (slot === "top-right") {
        return { x: area.x + halfWidth, y: area.y, width: area.width - halfWidth, height: halfHeight };
    }
    return { x: area.x + halfWidth, y: area.y + halfHeight, width: area.width - halfWidth, height: area.height - halfHeight };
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
