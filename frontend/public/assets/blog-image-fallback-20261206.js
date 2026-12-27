(function () {
    'use strict';

    const ossHost = 'yuzhongblog.oss-cn-guangzhou.aliyuncs.com';
    const replica = 'https://blog.shunjumc.cn/media-dr/yuzhongblog';
    const tried = new WeakMap();

    window.addEventListener('error', function (event) {
        const image = event.target;
        if (!(image instanceof HTMLImageElement)) return;
        let original;
        try { original = new URL(image.currentSrc || image.src, location.href); } catch { return; }
        if (original.hostname !== ossHost || original.protocol !== 'https:') return;
        if (!/^\/(?:content|cover|avatar|music-cover|game-covers\/steam)\//.test(original.pathname)) return;
        if (tried.get(image) === original.pathname) return;
        tried.set(image, original.pathname);
        image.removeAttribute('srcset');
        if (image.parentElement?.tagName === 'PICTURE') {
            for (const source of image.parentElement.querySelectorAll('source')) source.removeAttribute('srcset');
        }
        image.src = replica + original.pathname;
    }, true);
}());
