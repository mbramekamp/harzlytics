// Safari 27.2 (iPhone, iPad, Mac) zeigt die App sonst als leere weiße Seite, ohne Fehlermeldung: Der Browser macht
// aus Kommazahlen NaN, wenn sie per "tail call" an WebAssembly gehen, und Skiko ruft Skia immer so auf
// (WebKit-Bug 329421, JetBrains CMP-10986). Der Loader in composeApp/webpack/skikoNoTailCall.cjs schreibt diese
// Aufrufe um. Beide Dateien können weg, sobald niemand mehr Safari 27.2 nutzt.
// Das Semikolon vorn ist nötig: Die erzeugte Konfiguration davor endet ohne.
;(function () {
    const fs = require("fs");
    const path = require("path");

    // Gradle kopiert diese Datei in die erzeugte Webpack-Konfiguration; den Loader von dort aus aufwärts suchen
    function findLoader() {
        for (let dir = __dirname; ; dir = path.dirname(dir)) {
            const file = path.join(dir, "composeApp", "webpack", "skikoNoTailCall.cjs");
            if (fs.existsSync(file)) return file;
            if (path.dirname(dir) === dir) throw new Error("composeApp/webpack/skikoNoTailCall.cjs nicht gefunden");
        }
    }

    config.module.rules.push({ test: /[\\/]skiko\.mjs$/, use: [findLoader()] });

    // Build abbrechen, falls doch ein solcher Aufruf in der fertigen Datei landet (normal oder minifiziert)
    const tailCall = /=>\s*\([\w$]+\s*=\s*[\w$]+\._(?:\.[\w$]+|\["[^"]+"\])\)\(\.\.\.[\w$]+\)/;
    config.plugins.push({
        apply(compiler) {
            const { Compilation, WebpackError } = compiler.webpack;
            compiler.hooks.thisCompilation.tap("SkikoNoTailCall", (compilation) => {
                compilation.hooks.processAssets.tap(
                    { name: "SkikoNoTailCall", stage: Compilation.PROCESS_ASSETS_STAGE_ANALYSE },
                    (assets) => {
                        for (const [name, asset] of Object.entries(assets)) {
                            if (/\.m?js$/.test(name) && tailCall.test(asset.source().toString())) {
                                compilation.errors.push(new WebpackError(
                                    `${name}: Skia-Aufruf als tail call, Safari 27.2 bliebe weiß (webpack.config.d/skikoNoTailCall.js)`
                                ));
                            }
                        }
                    }
                );
            });
        },
    });
})();
