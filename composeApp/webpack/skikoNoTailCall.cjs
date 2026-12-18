// Webpack-Loader für skiko.mjs, eingebunden in webpack.config.d/skikoNoTailCall.js (dort steht der Grund).
//
// skiko.mjs reicht jeden Skia-Aufruf als "tail call" weiter:
//   (...a) => (name = loadedWasm._["name"])(...a)
// Ein Aufruf innerhalb von try ist nie ein tail call, und der Minifier baut ihn auch nicht zurück.
const WRAPPER = /\(\.\.\.(\w+)\) => \(([\w$]+) = loadedWasm\._\["([\w$]+)"\]\)\(\.\.\.\1\)/g;

module.exports = function skikoNoTailCall(source) {
    let count = 0;
    const result = source.replace(WRAPPER, (_, args, variable, name) => {
        count++;
        return `(...${args}) => { try { return (${variable} = loadedWasm._["${name}"])(...${args}); } catch (e) { throw e; } }`;
    });
    if (count === 0) {
        throw new Error("skikoNoTailCall: keine Skia-Aufrufe in skiko.mjs gefunden (Skiko-Update?), Muster anpassen");
    }
    return result;
};
