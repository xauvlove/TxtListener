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

Java 的 `\s` 默认只匹配 ASCII 空白（空格、`\t`、`\n`、`\r`、`\f`、`\x0B`）。中文文本、多段落等情况的处理结果见[已知问题与注意事项](#已知问题与注意事项)。

## 工作原理

1. 程序启动后打开一个 300×50、始终置顶的小窗口；如果**此时剪贴板里有文本**，就把自己注册为系统剪贴板的 `ClipboardOwner`，开始监听。
2. 每当其他程序改写剪贴板，本程序失去所有权，AWT 在事件分发线程上回调 `SystemClipboardMonitor.lostOwnership()`。
3. 程序取出剪贴板文本 → `Translater.fomart()` 清理空白 → 用 `clipboard.setContents(..., this)` 写回，同时重新登记为所有者，等待下一次变化。
4. 写回之后，窗口标题会闪烁两次「内容已更新」作为提示。

> **启动前请先复制一段文字。** 构造函数只在剪贴板里已有文本时才接管所有权。如果启动时剪贴板是空的或者是图片，窗口照常出现，但之后的复制都不会被处理。

程序本身**不做翻译**（`Translater` 只是当年的命名），也不联网、不保存历史记录。

## 仓库结构

```text
.
├── txtListener4.exe          # 打包好的成品（exe4j 封装，内含普通版）
└── 局部按键监听/
    ├── src/                  # Java 源码（GBK 编码）
    │   ├── non_Restart/      # 普通版：SystemClipboardMonitor + Translater
    │   └── restart/          # 重启版：SystemClipboardMonitor_ + Translater
    └── bin/                  # 已编译的 .class 文件（Java 7 字节码）
```

`txtListener4.exe` 是用 exe4j 的「JAR in EXE」模式打包的 64 位启动器，里面嵌着一个 Eclipse 导出的可运行 jar（`txtListener.jar`）。jar 里的类和 `bin/non_Restart` 逻辑一致，区别是没有 `package` 声明（主类是默认包下的 `SystemClipboardMonitor`）。

## 快速开始

### 方式一：直接运行成品（Windows）

1. 安装 **64 位的 Java 7 或 Java 8**。exe 内配置的 Java 版本范围是 1.7～1.8，启动器又是 64 位的，所以只装了 Java 9 及以上（如 11、17、21）或者 32 位 Java 时，很可能报「No JVM could be found」。电脑上有多个 Java 时，可以把 `EXE4J_JAVA_HOME` 环境变量指向 Java 8 的安装目录；exe 也会参考 `JAVA_HOME`、`JDK_HOME`。
2. 双击 `txtListener4.exe`，出现置顶小窗口即表示程序已启动（启动前剪贴板里要有文本，见上文）。
3. 随便复制一段带换行的文本，再粘贴出来验证效果。
4. 关闭小窗口即可退出。

> 双击没反应或者报找不到 JVM 时，先检查 Java 版本。也可以改用下面的源码方式，源码用新版 JDK 就能编译运行。

### 方式二：从源码运行

环境要求：

- JDK。已用 JDK 21 验证可以编译，只会出现弃用 API 的提示。
- 源码是 GBK 编码，编译时务必加 `-encoding GBK`，否则中文注释和字符串会乱码，甚至编译报错。
- 带图形界面的系统。剪贴板 API 依赖桌面环境，在 Windows 下的效果最符合预期。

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

> Linux/macOS 下如果系统 locale 不是 UTF-8，`javac` 可能因为中文目录名报 `file not found`。先执行 `export LANG=C.UTF-8` 再编译即可。

从源码运行时还要注意两点：

- 当前目录下没有 exe，所以按 F10 只会在控制台打印异常，窗口不会关闭。
- 重启版每处理一次剪贴板，都会尝试启动当前目录下的 `txtListener.exe`。找不到这个文件时只会打印异常，程序**不会退出**，会继续监听（见下文的版本差异）。

## 两个版本的区别

| | 普通版 `non_Restart` | 重启版 `restart` |
|---|---|---|
| 入口类 | `SystemClipboardMonitor` | `SystemClipboardMonitor_` |
| 剪贴板变化后 | 写回清理后的文本，继续监听 | 写回清理后的文本，然后在事件分发线程上等 3 秒（这段时间窗口没有响应），再启动 `txtListener.exe` 并关闭当前窗口 |
| 找不到要启动的 exe 时 | 只影响 F10 | 打印异常，窗口不关闭，继续监听；之后每次复制仍会卡 3 秒，并再报一次错 |
| 对应成品 | `txtListener4.exe` | 仓库里没有 |
| 用途 | 正常使用选这个 | 推测是当年为了绕开「监听一段时间后失效」准备的土办法（可能的原因见已知问题），一般不需要 |

此外，`restart` 版源码里重启的目标名是 `txtListener.exe`，`non_Restart` 版窗口的 F10 处理则写的是 `txtListener4.exe`，命名并不统一；自己重新打包时记得对齐文件名。

## 快捷键

窗口获得焦点时按下 **F10**，程序会启动工作目录下的 exe（普通版启动 `txtListener4.exe`，重启版启动 `txtListener.exe`），然后关闭当前窗口，相当于手动重启一次。

- 这是基于 Swing `KeyboardFocusManager` 的**应用内监听，只有小窗口聚焦时才有效，不是全局热键**（这也是目录名「局部按键监听」的由来）。窗口没焦点时按 F10 没有任何反应。
- 它依赖 exe 的文件名。exe 被改名，或者从源码运行（目录里没有 exe）时，按 F10 只会打印异常，窗口不会关闭。

## 代码说明

- `SystemClipboardMonitor(.java)`：剪贴板监听主逻辑，入口 `main()` 创建置顶窗口并注册监听。`lostOwnership()` 会先读一次文本存进局部变量 `text`，但这个变量后面没有用到；真正处理的是 `Translater.getSysClipboardText()` 再读一次的结果。
- `Translater.java`：剪贴板读写工具类。主流程实际只用到两个方法：
  - `getSysClipboardText()`：读取剪贴板文本，剪贴板里不是文本时返回空字符串；
  - `fomart(String)`：把连续空白压缩为一个空格（是 `format` 的拼写错误，源码里就叫这个名字）。
  - `setSysClipboardText(String)` 没有被调用。主流程直接用 `clipboard.setContents(tmp, this)` 写回；`setSysClipboardText` 传的所有者是 `null`，改用它的话，程序就收不到下一次剪贴板变化的通知。
  - 其余读写剪贴板图片、导出 RTF 到 `d:\test.rtf` 的方法也没有被调用，可以视为闲置代码。

## 已知问题与注意事项

- **会改写一切复制的文本**：包括代码、表格等对格式敏感的内容，需要保留原始格式时请先退出程序再复制。写回的是纯文本，所以从 Word、网页复制的粗体、链接、图文混排等格式也会丢失。
- **复制图片或文件也会被覆盖**：程序不检查剪贴板里是什么类型的内容。按源码逻辑，复制截图、图片、文件这类非文本内容时，读到的文本是空字符串，程序会把空字符串写回剪贴板，原来复制的东西就粘贴不出来了。（这一条是根据源码推断的，没有在 Windows 上实测。）
- **可能不声不响地停止监听**：剪贴板被其他程序占用时，`lostOwnership()` 里调用的 `isDataFlavorAvailable`、`getContents`、`setContents` 会抛出 `IllegalStateException`。源码只用 `sleep(1)` 来规避，没有捕获这个异常。一旦抛出，这次处理就中断了，程序也不再是剪贴板的所有者：窗口还在，但之后的复制都不会再被处理，只能重启程序（或按 F10）。这很可能就是「监听一段时间后失效」的原因。
- **空白处理的边界情况**（已用 JDK 实际运行 `fomart()` 验证）：
  - 多个段落会合成一行，段落之间的空行同样只变成一个空格；
  - 中文换行处也会插入空格，例如「这是第一行⏎这是第二行」会变成「这是第一行 这是第二行」；
  - 首尾的空白不会被去掉，只会被压缩成一个空格；
  - 不间断空格（U+00A0，在 PDF 和网页里很常见）和全角空格（U+3000）不在 `\s` 的范围内，会原样保留。
- 仓库没有构建脚本（Maven/Gradle），也没有自动化测试。`bin/` 下的 `.class` 是当年手动编译的产物，经字节码比对，和现有源码逻辑一致（只有循环语句的编译方式不同），重新编译以源码为准即可。
- 本项目为个人自用小工具，未附带开源许可证；如需二次分发，请先联系原作者确认。

## 环境

- 编译时间：约 2018 年 9 月（exe 内嵌 jar 的文件时间戳为 2018-09-19）；2019 年 3 月上传到 GitHub
- 语言：Java（字节码版本 51，即 Java 7）
- 打包方式：Eclipse 导出可运行 jar，再用 exe4j 封装成 64 位 exe（JAR in EXE 模式）
- 运行要求：exe 需要 64 位 Java 7～8；源码用较新的 JDK 也能编译
- 目标平台：Windows（源码理论上可在任何带桌面环境的系统运行）
