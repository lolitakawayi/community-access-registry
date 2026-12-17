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

request.interceptors.response.use(
    function (response) {
        // 文件下载（blob）直接放行
        if (response.config && response.config.responseType === 'blob') {
            return response;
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