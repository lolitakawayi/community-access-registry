/**
 * 统一 AXIOS 请求封装与全站公共交互。
 * 依赖：js/lib/axios.min.js（先于本文件引入）。
 *
 * 约定：
 *   - 后端统一返回 { code, message, data }，code=0 成功；
 *   - code=401 表示未登录，前端自动跳转登录页；
 *   - 业务失败时统一以 Promise.reject 抛给调用方处理。
 */

// 应用上下文路径，与 pom.xml <finalName> 保持一致，部署名变化时改这里即可
var CTX = '/community-access-registry';

var request = axios.create({
    baseURL: CTX,
    timeout: 15000
});

// 统一标记 AJAX 请求，使后端 AuthFilter 在未登录时返回 401 JSON 而非 302 跳转，
// 保证登录态失效时前端能正确识别并跳转登录页（而非把登录页 HTML 当作数据）。
request.defaults.headers.common['X-Requested-With'] = 'XMLHttpRequest';

request.interceptors.response.use(
    function (response) {
        // 文件下载（blob）直接放行；若服务端返回 JSON 错误（未登录/业务失败）则统一处理
        if (response.config && response.config.responseType === 'blob') {
            var contentType = response.headers['content-type'] || '';
            if (contentType.indexOf('application/json') === -1) {
                return response;
            }
            // 下载请求实际返回了 JSON（如未登录），解析后复用统一错误处理
            return response.data.text().then(function (text) {
                var res;
                try {
                    res = JSON.parse(text);
                } catch (e) {
                    res = { code: 1, message: '导出失败，请重试' };
                }
                if (res && res.code === 401) {
                    appNavigate(CTX + '/auth/login.html');
                }
                return Promise.reject(res);
            });
        }
        var res = response.data;
        if (res && typeof res === 'object' && 'code' in res) {
            if (res.code === 0) {
                return res;
            }
            if (res.code === 401) {
                appNavigate(CTX + '/auth/login.html');
            }
            return Promise.reject(res);
        }
        return res;
    },
    function (error) {
        return Promise.reject(error);
    }
);

// 便捷方法
var http = {
    get: function (url, params) {
        return request.get(url, { params: params });
    },
    post: function (url, data) {
        return request.post(url, data);
    },
    // 文件下载，返回 axios 响应（含 response.data Blob）
    download: function (url, params) {
        return request.get(url, { params: params, responseType: 'blob' });
    }
};

/* ==========================================================================
   全站动态视觉：几何背景、页面转场与导航
   ========================================================================== */

var VEIL_TEMPLATE = ''
    + '<div class="veil-layer veil-layer-1"></div>'
    + '<div class="veil-layer veil-layer-2"></div>'
    + '<div class="veil-layer veil-layer-3"></div>'
    + '<div class="veil-layer veil-layer-4">'
    + '  <div class="veil-brand">'
    + '    <span class="veil-brand-mark"></span>'
    + '    <span><span class="veil-brand-name">澜庭社区</span><br><span class="veil-brand-sub">LANTING RESIDENCE</span></span>'
    + '  </div>'
    + '</div>';

var pageLeaveTimer = null;

function prefersReducedMotion() {
    return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches);
}

function ensureAmbient() {
    if (document.querySelector('.ambient')) { return; }
    var ambient = document.createElement('div');
    ambient.className = 'ambient';
    ambient.setAttribute('aria-hidden', 'true');
    ambient.innerHTML = '<i class="geo geo-a"></i><i class="geo geo-b"></i><i class="geo geo-c"></i>'
        + '<i class="geo geo-d"></i><i class="geo geo-e"></i><i class="geo geo-f"></i><i class="geo geo-g"></i>';
    if (document.body.firstChild) {
        document.body.insertBefore(ambient, document.body.firstChild);
    } else {
        document.body.appendChild(ambient);
    }
}

function ensurePageVeil() {
    var veil = document.getElementById('pageVeil');
    if (!veil) {
        veil = document.createElement('div');
        veil.id = 'pageVeil';
        veil.className = 'page-veil';
        veil.setAttribute('aria-hidden', 'true');
        veil.innerHTML = VEIL_TEMPLATE;
        document.body.appendChild(veil);
    }
    return veil;
}

/**
 * 带几何色带转场的站内跳转。供所有页面脚本复用。
 */
function appNavigate(url) {
    if (!url) { return; }
    var veil = ensurePageVeil();
    if (prefersReducedMotion()) {
        window.location.href = url;
        return;
    }
    if (pageLeaveTimer || veil.classList.contains('is-leaving')) { return; }
    veil.classList.remove('is-entering');
    // 重新触发色带进入动画
    void veil.offsetWidth;
    veil.classList.add('is-leaving');
    pageLeaveTimer = window.setTimeout(function () {
        window.location.href = url;
    }, 800);
}

function initSiteMotion() {
    if (!document.body) { return; }
    ensureAmbient();
    var veil = ensurePageVeil();
    var reduce = prefersReducedMotion();

    if (veil.classList.contains('is-entering')) {
        if (reduce) {
            veil.classList.remove('is-entering');
        } else {
            window.setTimeout(function () {
                veil.classList.remove('is-entering');
            }, 920);
        }
    }

    // 拦截站内链接，统一走色带离场动效；新标签页、下载、锚点与外部链接保持原生行为
    document.addEventListener('click', function (e) {
        if (e.defaultPrevented || (typeof e.button === 'number' && e.button !== 0)
            || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) {
            return;
        }
        var anchor = e.target && e.target.closest ? e.target.closest('a[href]') : null;
        if (!anchor) { return; }
        if (anchor.target && anchor.target !== '_self') { return; }
        if (anchor.hasAttribute('download')) { return; }
        var href = anchor.getAttribute('href') || '';
        if (!href || href.charAt(0) === '#' || /^(javascript:|mailto:|tel:|blob:|data:)/i.test(href)) { return; }
        var url;
        try {
            url = new URL(anchor.href, window.location.href);
        } catch (err) {
            return;
        }
        if (url.origin !== window.location.origin) { return; }
        // 同页锚点交给浏览器平滑滚动
        if (url.pathname === window.location.pathname && url.search === window.location.search && url.hash) {
            return;
        }
        e.preventDefault();
        appNavigate(url.href);
    });

    window.addEventListener('pageshow', function (event) {
        if (!event.persisted) { return; }
        if (pageLeaveTimer) {
            window.clearTimeout(pageLeaveTimer);
            pageLeaveTimer = null;
        }
        var current = document.getElementById('pageVeil');
        if (current) {
            current.classList.remove('is-leaving', 'is-entering');
        }
    });
}

window.appNavigate = appNavigate;

/* ==========================================================================
   项目统一系统提示弹窗（与全站蓝白几何风格一致）
   ========================================================================== */

/**
 * 项目统一系统提示弹窗（替代浏览器原生 alert / confirm）。
 * - appAlert(message, type)：单按钮提示，type 可选 success / error / warning / info；
 * - appConfirm(message)：双按钮确认，返回 Promise<boolean>。
 */
function appAlert(message, type) {
    var conf = {
        success: { icon: '✓', color: '#0c7d6b' },
        error: { icon: '×', color: '#cf3f57' },
        warning: { icon: '!', color: '#a8661b' },
        info: { icon: 'i', color: '#1554e0' }
    }[type || 'info'];

    var $mask = $('<div class="app-modal-mask"></div>');
    var $box = $('<div class="app-modal" role="alertdialog" aria-modal="true"></div>');
    $box.append($('<div class="app-modal-icon" aria-hidden="true"></div>').css('background', conf.color).text(conf.icon));
    $box.append($('<div class="app-modal-body"></div>').text(message || ''));
    var $footer = $('<div class="app-modal-footer"></div>');
    var $ok = $('<button type="button" class="app-modal-btn primary">确定</button>');
    $ok.on('click', function () { $mask.remove(); });
    $footer.append($ok);
    $box.append($footer);
    $mask.append($box);
    $('body').append($mask);
    $ok.trigger('focus');
}

function appConfirm(message) {
    return new Promise(function (resolve) {
        var $mask = $('<div class="app-modal-mask"></div>');
        var $box = $('<div class="app-modal" role="dialog" aria-modal="true"></div>');
        $box.append($('<div class="app-modal-icon" aria-hidden="true"></div>').css('background', '#a8661b').text('!'));
        $box.append($('<div class="app-modal-body"></div>').text(message || ''));
        var $footer = $('<div class="app-modal-footer"></div>');
        var $cancel = $('<button type="button" class="app-modal-btn secondary">取消</button>');
        var $ok = $('<button type="button" class="app-modal-btn primary">确定</button>');
        function close(val) {
            $mask.remove();
            resolve(val);
        }
        $cancel.on('click', function () { close(false); });
        $ok.on('click', function () { close(true); });
        $mask.on('click', function (e) {
            if (e.target === this) { close(false); }
        });
        $footer.append($cancel).append($ok);
        $box.append($footer);
        $mask.append($box);
        $('body').append($mask);
        $cancel.trigger('focus');
    });
}

$(function () {
    initSiteMotion();
});
