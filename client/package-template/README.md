# MGC 国服客户端工具

## 7.3 连接检查

在 MGC 面板启动服务后，双击 `AstaPS-Check.cmd`。工具会按本地安装清单核对国服 7.3.0 的四个关键文件，并检查服务端 HTTP 状态和版本。默认读取同目录 `profile.json` 的 `serverUrl`，没有配置文件时使用本机 MGC 的 HTTP 端口。

只检查客户端时，在本目录运行 `powershell.exe -NoProfile -File .\Test-MGCConnection.ps1 -ClientOnly`。需要指定游戏目录时加上 `-GameDirectory "游戏目录"`。检查不修改游戏文件，不提交账号信息，也不验证 UDP 或游戏内登录。

## 7.2 一键连接包模板

配合完整的国服 Windows 7.2.0 客户端使用。此目录保留连接器源码；DLL 按 [客户端说明](../README.md) 编译。

1. 将本目录复制为分发文件夹，把编译生成的 `ext.dll`、`client/tools/patch_game.ps1`、`client/tools/game_path.ps1` 放入同一文件夹。
2. 放入对应服务器的 SDK 登录公钥，文件名为 `passport-public.pem`。沿用现有安装脚本的公钥格式；服务器私钥留在服务器端。
3. 将 `profile.example.json` 复制为 `profile.json`，填写服务器地址和已创建账号的资料。为每位朋友分配不同的新账号及密码；个人配置留在分发包中，不纳入源码提交。
4. 双击 `AstaPS-Connect.cmd`。首次在游戏登录界面手动输入账号和密码；连接器负责配置补丁与启动游戏。

`AstaPS-Restore.cmd` 调用现有安装器还原客户端 DLL。

`serverUrl` 只支持 `http://IPv4:port`。远程连接需要登录 HTTP API 的 TCP 映射及游戏 UDP 映射；所选线路必须允许这种 HTTP API。初次配置会请求客户端目录写入权限，并关闭客户端资源自动下载以保持 7.2 资源。