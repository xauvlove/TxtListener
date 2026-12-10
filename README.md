# TxtListener

解决从 PDF、网页复制英文时粘贴出来全是断行的问题：后台监听剪贴板，复制时把换行、连续空格、制表符压成一个空格再写回，之后直接粘贴即可。

**目录：**[效果](#效果) · [工作原理](#工作原理) · [仓库结构](#仓库结构) · [使用方法](#使用方法) · [两个版本的区别](#两个版本的区别) · [快捷键](#快捷键) · [代码速览](#代码速览) · [测试用例](#测试用例) · [已知的坑](#已知的坑) · [环境信息](#环境信息)

## 效果

复制时：

```text
The quick brown
fox jumps  over
	the lazy dog.
```

粘贴出来：

```text
The quick brown fox jumps over the lazy dog.
```

背后就一行代码（`Translater.fomart()`）：

```java
str.replaceAll("\\s{1,}", " ");
```

Java 的 `\s` 只认 ASCII 空白（空格、`\t`、`\n`、`\r`、`\f`、`\x0B`），中文和段落的情况见[已知的坑](#已知的坑)。

## 工作原理

1. 启动后弹出一个 300×50 的置顶小窗口。如果这时剪贴板里有文字，它就把自己登记成剪贴板的“主人”（`ClipboardOwner`）开始监听。
2. 别的程序往剪贴板里一写东西，它就失去“主人”身份，AWT 随即在事件分发线程上调用 `lostOwnership()`。
3. 它读出文字，用 `fomart()` 压掉多余空白，再 `clipboard.setContents(..., this)` 写回并重新当上“主人”，等下一次复制。
4. 写完后窗口标题闪两下「内容已更新」。

> **启动前先随便复制一段文字。** 只有启动时剪贴板里已有文字它才会开始监听；剪贴板是空的或放着图片，窗口照样出现，但之后复制什么都不会处理。

它**不翻译**（`Translater` 只是当年随手起的名字），也不联网、不留记录。

## 仓库结构

```text
.
├── txtListener4.exe          # 打包好的成品（exe4j 封装，里面是普通版）
└── 局部按键监听/
    ├── src/                  # Java 源码（GBK 编码）
    │   ├── non_Restart/      # 普通版：SystemClipboardMonitor + Translater
    │   └── restart/          # 重启版：SystemClipboardMonitor_ + Translater
    ├── test/                 # 不依赖第三方框架的 Java 测试用例
    └── bin/                  # 编译好的 .class 文件（Java 7 字节码）
```

`txtListener4.exe` 是 exe4j 用「JAR in EXE」模式打的 64 位启动器，里面装一个 Eclipse 导出的可运行 jar（`txtListener.jar`），代码和 `bin/non_Restart` 是同一套逻辑，只是没写 `package`，主类直接是默认包下的 `SystemClipboardMonitor`。

## 使用方法

> 两种方式启动前都要先随便复制一段文字，否则不会开始监听（见[工作原理](#工作原理)）。

### 方式一：双击 exe（Windows，推荐）

需 **64 位 Java 7 或 8**（只认 1.7～1.8，Java 9+ 或 32 位 Java 会报「No JVM could be found」；多版本共存时把 `EXE4J_JAVA_HOME` 指向 Java 8）。双击 `txtListener4.exe`，出现置顶小窗口即可使用，关窗口退出。不想装旧版 Java 就用方式二。

### 方式二：从源码运行

需 JDK（新版亦可）+ 图形界面。源码是 GBK 编码，编译**必须**加 `-encoding GBK`，否则中文乱码甚至编译失败；Linux/macOS 若报中文目录 `file not found`，先 `export LANG=C.UTF-8`。

```bash
cd 局部按键监听

# 普通版
javac -encoding GBK -d bin src/non_Restart/*.java
java -cp bin non_Restart.SystemClipboardMonitor

# 重启版
javac -encoding GBK -d bin src/restart/*.java
java -cp bin restart.SystemClipboardMonitor_
```

注意：源码方式目录里没有 exe，按 F10 只打印异常、不关窗口；重启版每处理一次会启动同目录的 `txtListener.exe`，找不到只报异常、继续监听。

## 两个版本的区别

| | 普通版 `non_Restart` | 重启版 `restart` |
|---|---|---|
| 入口类 | `SystemClipboardMonitor` | `SystemClipboardMonitor_` |
| 复制之后 | 写回清理好的文字，接着监听 | 写回清理好的文字，然后在事件分发线程上干等 3 秒（窗口卡住），再启动 `txtListener.exe`，把自己关掉 |
| 找不到要启动的 exe 时 | 只影响 F10 | 打印异常，窗口不关，继续监听；之后每复制一次仍会卡 3 秒、再报一次错 |
| 对应的成品 | `txtListener4.exe` | 仓库里没有 |
| 什么时候用 | 平时用这个就行 | 专门对付「用着用着就失效」的土办法：每复制一次就把自己重启一遍（原因见[已知的坑](#已知的坑)），一般用不上 |

小坑：`restart` 版重启的目标叫 `txtListener.exe`，`non_Restart` 版 F10 启动的却是 `txtListener4.exe`，名字没统一；自己重新打包时记得对上。

## 快捷键

小窗口有焦点时按 **F10**：启动工作目录下的 exe（普通版 `txtListener4.exe`，重启版 `txtListener.exe`），再关掉当前窗口，相当于手动重启。

- 用 Swing 的 `KeyboardFocusManager` 做的**程序内监听，不是全局热键**，只有小窗口有焦点才管用——目录名「局部按键监听」由此而来；窗口没焦点时按 F10 毫无反应。
- 认的是 exe 文件名：改名了或从源码运行（目录里没有 exe），按 F10 只会打印异常，窗口不关。

## 代码速览

- `SystemClipboardMonitor(.java)`：主逻辑。`main()` 建置顶窗口、注册监听；`lostOwnership()` 开头把文字读进局部变量 `text` 却没用上，真正处理的是 `Translater.getSysClipboardText()` 又读一遍的结果。
- `Translater.java`：剪贴板读写工具类，主流程只用两个方法：
  - `getSysClipboardText()`：读剪贴板文字，不是文字就返回空串；
  - `fomart(String)`：连续空白压成一个空格（`format` 拼错，源码里就这样）。
  - 其余方法都没被调用，当它们不存在：`setSysClipboardText()`（传的“主人”是 `null`，换成它程序就收不到下一次变化通知）、读写图片、把 RTF 导出到 `d:\test.rtf`。

## 测试用例

测试文件：[局部按键监听/test/TranslaterTest.java](局部按键监听/test/TranslaterTest.java)。

包含两个用例，每个用例都覆盖 `non_Restart.Translater` 和 `restart.Translater` 的 `fomart()`：

| 用例 | 输入（Java 字符串字面量） | 预期输出（Java 字符串字面量） |
|---|---|---|
| 混合空白合并 | `"The\tquick\r\nbrown  fox\njumps."` | `"The quick brown fox jumps."` |
| 空字符串保持不变 | `""` | `""` |

用例使用显式 `AssertionError` 校验，无需第三方测试框架或 `-ea` 参数；只测试字符串处理，不访问剪贴板、不启动图形界面。此次仅编写，未编译或运行。

## 已知的坑

- **所有复制的文字都会被改**，代码、表格也不例外；想保留原样就先关掉程序。写回的是纯文本，从 Word、网页复制的粗体、链接、图文混排格式全丢。
- **复制图片、文件也会被清掉**：它不管剪贴板里装的是什么，读到空串就把空串写回去，原来复制的东西再也粘贴不出来。
- **会悄悄停止监听**：剪贴板被别的程序占用时，`lostOwnership()` 里的 `isDataFlavorAvailable`、`getContents`、`setContents` 会抛 `IllegalStateException`；源码只 `sleep(1)` 躲一下，没捕获。一旦抛出，这次处理中断，程序也不再是“主人”——窗口还在，之后复制什么都不会处理，只能重启（或按 F10）。「用着用着就失效」就是这个。
- **空白处理的边界情况**（都用 JDK 实跑过 `fomart()`）：
  - 多个段落挤成一行，段落间空行也只剩一个空格；
  - 中文换行处会多出一个空格：「这是第一行⏎这是第二行」→「这是第一行 这是第二行」；
  - 首尾空白不删，只压成一个空格；
  - 不间断空格（U+00A0，PDF/网页常见）和全角空格（U+3000）不在 `\s` 内，原样保留。
- 没有构建脚本（Maven/Gradle）；现有独立 Java 测试用例见[测试用例](#测试用例)。`bin/` 里的 `.class` 是当年手动编译的，比对过字节码，与现在的源码逻辑一致（只是循环语句编译出的写法不同）；重编直接用源码即可。
- 自用小工具，没有开源许可证，二次分发前先联系原作者。

## 环境信息

- 编译时间：2018 年 9 月（exe 内 jar 的时间戳是 2018-09-19），2019 年 3 月传到 GitHub
- 语言：Java（字节码版本 51，即 Java 7）
- 打包：Eclipse 导出可运行 jar，再用 exe4j 封成 64 位 exe（JAR in EXE 模式）
- 运行要求：exe 需 64 位 Java 7～8；源码用新版 JDK 也能编译
- 平台：Windows；源码在其他带桌面环境的系统上也能跑，只是 Windows 上体验最好
