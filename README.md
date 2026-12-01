# TxtListener

一个常驻后台的 Windows 剪贴板小工具：**监听系统剪贴板，一旦复制了文本，就自动把其中连续的空白（换行、多个空格、制表符）压缩成一个空格，再写回剪贴板。**

典型场景：从 PDF、网页复制英文段落时，原文的硬换行会把句子切得七零八落。先让 TxtListener 把断行清掉，再粘贴到翻译软件或文档里，就不用手动逐行拼了。

## 效果示例

复制前（剪贴板内容）：

```text
The quick brown
fox jumps  over
	the lazy dog.
```

粘贴时实际得到：

```text
The quick brown fox jumps over the lazy dog.
```

处理规则只有一条（`Translater.fomart()`）：把所有连续空白字符替换为单个空格：

```java
str.replaceAll("\\s{1,}", " ");
```

## 工作原理

1. 程序启动后打开一个 300×50、始终置顶的小窗口，并把自己注册为系统剪贴板的 `ClipboardOwner`。
2. 每当剪贴板内容变化，系统回调 `SystemClipboardMonitor.lostOwnership()`。
3. 程序取出剪贴板文本 → `Translater.fomart()` 清理空白 → 把清理后的文本写回剪贴板，并重新注册自己为所有者，等待下一次变化。
4. 处理成功后，窗口标题会闪烁两次「内容已更新」作为提示。

程序本身**不做翻译**（`Translater` 只是当年的命名），也不联网、不保存历史记录。

## 仓库结构

```text
.
├── txtListener4.exe          # 打包好的成品（exe4j 封装的 Java 程序）
└── 局部按键监听/
    ├── src/                  # Java 源码（GBK 编码）
    │   ├── non_Restart/      # 普通版：SystemClipboardMonitor + Translater
    │   └── restart/          # 重启版：SystemClipboardMonitor_ + Translater
    └── bin/                  # 已编译的 .class 文件（Java 7 字节码）
```

## 快速开始

### 方式一：直接运行成品（Windows）

1. 安装 Java 运行时（JRE）。`txtListener4.exe` 是用 exe4j 封装的 Java 程序，本质上仍需要 JRE 才能启动；找不到 Java 时请设置 `EXE4J_JAVA_HOME` 环境变量指向 JDK/JRE 目录。
2. 双击 `txtListener4.exe`，出现置顶小窗口即表示已在监听。
3. 随便复制一段带换行的文本，再粘贴出来验证效果。
4. 关闭小窗口即可退出。

> 注意：该 exe 在 2019 年打包，年代较久。若双击无反应，可改用下面的源码方式运行。

### 方式二：从源码运行

环境要求：JDK（源码为 GBK 编码，编译时务必指定 `-encoding GBK`，否则注释乱码甚至报错）、带图形界面的系统（剪贴板 API 依赖桌面环境，Windows 下体验最符合预期）。

```bash
# 进入源码目录
cd 局部按键监听

# 编译普通版
javac -encoding GBK -d bin src/non_Restart/*.java

# 运行普通版
java -cp bin non_Restart.SystemClipboardMonitor
```

重启版同理：

```bash
javac -encoding GBK -d bin src/restart/*.java
java -cp bin restart.SystemClipboardMonitor_
```

注意重启版运行时，当前目录下需要能找到它要重启的目标程序（见下文差异说明），否则只会在处理完剪贴板后报错退出。

## 两个版本的区别

| | 普通版 `non_Restart` | 重启版 `restart` |
|---|---|---|
| 入口类 | `SystemClipboardMonitor` | `SystemClipboardMonitor_` |
| 剪贴板变化后 | 写回清理后的文本，继续监听 | 写回清理后的文本，等待 3 秒后重新启动 `txtListener.exe` 并关闭自身 |
| 用途 | 正常使用选这个 | 当年为绕开「监听一段时间后失效」准备的土办法，一般不需要 |

此外，`restart` 版源码里重启的目标名是 `txtListener.exe`，`non_Restart` 版窗口的 F10 处理则写的是 `txtListener4.exe`，命名并不统一；自己重新打包时记得对齐文件名。

## 快捷键

窗口获得焦点时按下 **F10**，会重新启动一份程序并关闭当前窗口。

注意：这是基于 Swing `KeyboardFocusManager` 的**应用内监听，只有小窗口聚焦时才有效，不是全局热键**（这也是目录名「局部按键监听」的由来）。窗口没焦点时按 F10 没有任何反应。

## 代码说明

- `SystemClipboardMonitor(.java)`：剪贴板监听主逻辑，入口 `main()` 创建置顶窗口并注册监听。
- `Translater.java`：剪贴板读写工具类。实际被用到的只有三个方法：
  - `getSysClipboardText()` 读取剪贴板文本；
  - `fomart(String)`（原名如此，非笔误修正）把连续空白压缩为一个空格；
  - `setSysClipboardText(String)` 写回剪贴板。
  - 其余读写剪贴板图片、导出 RTF 到 `d:\test.rtf` 的方法未被主流程调用，可视为闲置代码。

## 已知问题与注意事项

- **会改写一切复制的文本**：包括代码、表格等对格式敏感的内容，需要保留原始格式时请先退出程序再复制。
- 仅处理纯文本，复制图片、文件不受影响。
- 剪贴板被其他程序占用时可能偶发 `IllegalStateException`，源码里用短暂 `sleep` 规避，极端情况下仍可能漏处理一次。
- 仓库没有构建脚本（Maven/Gradle）和自动化测试，`bin/` 下的 `.class` 为当年手动编译产物，与源码可能存在细微差异，建议以源码重新编译为准。
- 本项目为个人自用小工具，未附带开源许可证；如需二次分发，请先联系原作者确认。

## 环境

- 开发/打包时间：2019 年
- 语言：Java（字节码版本 51，即 Java 7）
- 打包工具：exe4j
- 目标平台：Windows（源码理论上可在任何带桌面环境的系统运行）
