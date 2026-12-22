/**
 * 统一 AXIOS 请求封装（阶段一地基契约 5.4）。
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
                    window.location.href = CTX + '/auth/login.html';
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
                window.location.href = CTX + '/auth/login.html';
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

/**
 * 项目统一系统警告弹窗（替代浏览器原生 alert / confirm，保证全站风格一致）。
 * - appAlert(message, type)：单按钮提示，type 可选 success / error / warning / info；
 * - appConfirm(message)：双按钮确认，返回 Promise<boolean>，点「确定」resolve(true)，点「取消」resolve(false)。
 */
function appAlert(message, type) {
    var conf = {
        success: { icon: '✓', color: '#67c23a' },
        error: { icon: '×', color: '#f56c6c' },
        warning: { icon: '!', color: '#e6a23c' },
        info: { icon: 'i', color: '#409eff' }
    }[type || 'info'];

    var $mask = $('<div class="app-modal-mask"></div>');
    var $box = $('<div class="app-modal"></div>');
    $box.append($('<div class="app-modal-icon"></div>').css('background', conf.color).text(conf.icon));
    $box.append($('<div class="app-modal-body"></div>').text(message || ''));
    var $footer = $('<div class="app-modal-footer"></div>');
    var $ok = $('<button type="button" class="app-modal-btn primary">确定</button>');
    $ok.on('click', function () { $mask.remove(); });
    $footer.append($ok);
    $box.append($footer);
    $mask.append($box);
    $('body').append($mask);
}

function appConfirm(message) {
    return new Promise(function (resolve) {
        var $mask = $('<div class="app-modal-mask"></div>');
        var $box = $('<div class="app-modal"></div>');
        $box.append($('<div class="app-modal-icon"></div>').css('background', '#e6a23c').text('!'));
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
    });
}