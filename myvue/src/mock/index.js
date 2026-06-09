import Mock from "mockjs";

Mock.setup({
    timeout: 1000
})

// 登录接口
Mock.mock(/\/user\/login/, "post", (opt) => {
    const { username, password } = JSON.parse(opt.body);
    if (username === "admin" && password === "123") {
        return {
            code: 200,
            msg: "成功登录",
            data: {
                username,
                token: username + "@eyJhbGciOiJIUzUxMiJ9.IsImV4cC",
            }
        };
    } else {
        return { code: -1, msg: "用户名或密码错误" };
    }
});

// 注册接口（按需添加）
Mock.mock(/\/user\/register/, "post", (opt) => {
    const { username, password } = JSON.parse(opt.body);
    // 简单模拟注册逻辑
    if (username && password) {
        return { code: 200, msg: "注册成功" };
    } else {
        return { code: -1, msg: "用户名已存在" };
    }
});