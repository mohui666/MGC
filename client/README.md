# Windows 客户端补丁源码

`patch/` 包含原 7.1 补丁的 Rust 源码、依赖锁文件与许可证；`tools/` 包含部署和还原脚本。服务端已更新至 7.3，目标客户端为 7.3。国服 7.3 可用[连接检查](package-template/README.md)验证关键文件和服务端版本，启动模板仍限于 7.2。

7.3 客户端尚未实机验证。IFix 捕获模块绑定已验证的 7.1 样本，不能视为已支持 7.3；样本不匹配时沿用现有检查跳过钩子。7.3 协议的已知缺口见 [协议说明](../docs/protocol-generation-7.3.md)。

## 编译

需要 Windows x64、Rust 1.97.1 及 Visual C++ 构建工具。在仓库根目录执行：

```powershell
cargo +1.97.1 build --release --locked --manifest-path client/patch/Cargo.toml
```

输出为 `client/patch/target/release/ext.dll`。测试使用：

```powershell
cargo +1.97.1 test --lib --locked --manifest-path client/patch/Cargo.toml
```

`ASTAPS_TEST_CLIENT` 可指定本机 `YuanShen.exe`，用于可选的客户端区段扫描测试；未设置时不读取游戏文件。

## 部署与启动

关闭游戏，在有游戏目录写入权限的 PowerShell 中执行，并将示例路径替换为自己的安装目录：

```powershell
$gameDirectory = 'D:\Games\Genshin Impact Game'
./client/tools/patch_game.ps1 -Mode apply -GameDirectory $gameDirectory -ServerUrl 'http://127.0.0.1:8088'

$env:ASTAPS_SERVER_URL = 'http://127.0.0.1:8088'
$env:LUNAGC_DISABLE = 'misc,console,ifix'
$env:LUNAGC_LOCAL_RECHARGE = '1'
Start-Process -FilePath (Join-Path $gameDirectory 'YuanShen.exe') -WorkingDirectory $gameDirectory
```

连接其他主机时，部署参数和 `ASTAPS_SERVER_URL` 必须使用同一个服务器地址。也可以在游戏可执行文件旁创建 `astaps-client.json`，内容为 `serverUrl` 和可选的 `localRecharge`，示例：

```json
{"serverUrl":"http://127.0.0.1:8088","localRecharge":true}
```

不提供 `-GameDirectory` 时，脚本从 `GAME_PATH`、仓库根目录的 `.env.local` / `.env` 或启动器注册表解析路径。查看或还原补丁：

```powershell
./client/tools/patch_game.ps1 -Mode status -GameDirectory $gameDirectory
./client/tools/patch_game.ps1 -Mode reset -GameDirectory $gameDirectory
```

部署脚本默认使用仓库的服务器登录公钥，连接自行更换密钥的服务器时，通过 `-PassportPublicKeyPath` 指定对应公钥。源码中的 `server_public_key.bin` 和 `sdk_public_key.xml` 都是公钥；服务器私钥不应分发给客户端。

## 来源与许可

服务端许可证见根目录 LICENSE。客户端补丁在 `patch/LICENSE` 的 GPL-3.0 许可证下提供；原始项目与修改说明见 [patch/README.md](patch/README.md)。保留 xeondev、oureveryday、capyb2222 及原项目贡献者的署名。

此目录只发布源码，不包含游戏文件、编译 DLL、账号、聊天记录、个人连接配置或运行日志。

## 好友连接包与远程映射

[package-template/](package-template/README.md) 提供本次连接包的通用源码和空白配置。每份个人包填写不同的已创建账号，首次在游戏内手动登录。连接器沿用现有安装/还原脚本，账号权限由服务器管理。

当前补丁只接受 `http://IPv4:port`。远程映射需要同一节点上的 HTTP API TCP 入口与游戏 UDP 入口。若公网 UDP 端口与本地不同，设置 `server.game.accessPort` 为公网 UDP 端口，并将 `server.game.accessAddress`、`server.http.accessAddress` 留空：直接访问 bindAddress、127.0.0.1 或 localhost 时返回本地游戏端口，其他 Host 返回公网游戏端口。显式配置 accessAddress 或多个 regions 时保留原有端口优先规则。

保持 HTTP 的 `bindLoopback` 和控制台的 `webConsole.localOnly` 开启；隧道指向服务器实际 LAN 监听地址，控制台仍通过本机回环地址操作。个人账号密码、映射密钥和运行配置不随公开源码发布。
### 商城搜索邮件的公网入口

邮件生成时没有 HTTP 请求上下文。若公网映射的主机或端口与 LAN 监听地址不同，启动服务端时在 `-jar` 前指定 `-Dastaps.shopSearchUrl=http://203.0.113.10:52286`，将示例替换为实际公网 HTTP 源地址。该设置只控制商城搜索邮件的浏览器入口，不改变原有 LAN/公网游戏地址选择。未指定时沿用现有 HTTP accessAddress/accessPort 配置。

地址只包含 HTTP(S) 协议、主机和端口；个人令牌仍位于 `#token=...` 片段，页面通过原有请求头鉴权。更新配置后由玩家重新向助手发送“商城搜索”获取新邮件，旧邮件不会自动改写。
