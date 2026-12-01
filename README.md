# TxtListener

从 PDF 或网页复制英文，粘贴出来全是断行？TxtListener 就是用来解决这个问题的。

它在后台盯着剪贴板。你一复制文字，它就把里面的换行、连续空格、制表符统统压成一个空格，再放回剪贴板。之后直接粘贴到翻译软件或文档里就行，不用再一行一行手动拼。

## 效果

复制的时候是这样：

```text
The quick brown
fox jumps  over
	the lazy dog.
```

粘贴出来变成这样：

```text
The quick brown fox jumps over the lazy dog.
```

背后其实就一行代码（`Translater.fomart()`）：

```java
str.replaceAll("\\s{1,}", " ");
```

注意，Java 的 `\s` 默认只认 ASCII 空白（空格、`\t`、`\n`、`\r`、`\f`、`\x0B`）。中文、多段落这些情况会被处理成什么样，可以看后面的[已知的坑](#已知的坑)。

## 它是怎么工作的

1. 启动后会弹出一个 300×50 的小窗口，一直置顶。如果这时候剪贴板里有文字，它就把自己登记成剪贴板的“主人”（`ClipboardOwner`），开始监听。
2. 别的程序一往剪贴板里写东西，它就失去了“主人”身份，AWT 会在事件分发线程上调用它的 `SystemClipboardMonitor.lostOwnership()`。
3. 它把文字读出来，用 `Translater.fomart()` 清掉多余的空白，再用 `clipboard.setContents(..., this)` 写回去，顺便重新当上“主人”，等着下一次复制。
4. 写完之后，窗口标题会闪两下「内容已更新」，告诉你处理好了。

> **启动之前先随便复制一段文字。** 只有启动时剪贴板里已经有文字，它才会开始监听。要是剪贴板是空的或者放着图片，窗口照样会出来，但之后你复制什么它都不会处理。

顺便说一句，它**不会翻译**，`Translater` 只是当年随手起的名字。它也不联网，不保存任何记录。

## 仓库里有什么

```text
.
├── txtListener4.exe          # 打包好的成品（exe4j 封装，里面是普通版）
└── 局部按键监听/
    ├── src/                  # Java 源码（GBK 编码）
    │   ├── non_Restart/      # 普通版：SystemClipboardMonitor + Translater
    │   └── restart/          # 重启版：SystemClipboardMonitor_ + Translater
    └── bin/                  # 编译好的 .class 文件（Java 7 字节码）
```

`txtListener4.exe` 是用 exe4j 的「JAR in EXE」模式打包出来的 64 位启动器，里面装着一个 Eclipse 导出的可运行 jar（`txtListener.jar`）。jar 里的代码和 `bin/non_Restart` 是同一套逻辑，只是没写 `package`，主类直接就是默认包下的 `SystemClipboardMonitor`。

## 怎么用

### 方式一：直接双击 exe（Windows）

1. 先装好 **64 位的 Java 7 或 Java 8**。这个 exe 只认 1.7～1.8 版本的 Java，启动器也是 64 位的。如果你电脑上只有 Java 9 及以上（比如 11、17、21），或者只有 32 位的 Java，它会报「No JVM could be found」。装了好几个 Java 的话，把环境变量 `EXE4J_JAVA_HOME` 指向 Java 8 的目录就行，它也会去看 `JAVA_HOME` 和 `JDK_HOME`。
2. 双击 `txtListener4.exe`，看到置顶的小窗口就说明已经运行起来了（别忘了启动前剪贴板里要有文字）。
3. 随便复制一段带换行的文字，粘贴出来看看效果。
4. 不想用了，关掉小窗口就退出了。

> 双击没反应或者提示找不到 JVM 的话，先检查 Java 版本。不想装旧版 Java，可以用下面的源码方式，新版 JDK 也能运行。

### 方式二：从源码运行

你需要准备：

- 一个 JDK。用 JDK 21 编译没问题，只会提示用到了已弃用的 API。
- 编译时记得加 `-encoding GBK`。源码是 GBK 编码的，不加的话中文注释和字符串会变成乱码，严重的时候直接编译失败。
- 一个有图形界面的系统。剪贴板 API 离不开桌面环境，在 Windows 上用效果最好。

```bash
# 进入源码目录
cd 局部按键监听

# 编译普通版
javac -encoding GBK -d bin src/non_Restart/*.java

# 运行普通版
java -cp bin non_Restart.SystemClipboardMonitor
```

重启版也一样：

```bash
javac -encoding GBK -d bin src/restart/*.java
java -cp bin restart.SystemClipboardMonitor_
```

> 在 Linux/macOS 上，如果系统 locale 不是 UTF-8，`javac` 会因为中文目录名报 `file not found`。先执行 `export LANG=C.UTF-8` 再编译就好了。

从源码运行的时候，有两点要知道：

- 当前目录下没有 exe，所以按 F10 只会在控制台打印一串异常，窗口不会关。
- 重启版每处理一次剪贴板，都会去启动当前目录下的 `txtListener.exe`。找不到这个文件的话只是打印异常，程序**不会退出**，照样继续监听（区别见下一节）。

## 两个版本有什么不同

| | 普通版 `non_Restart` | 重启版 `restart` |
|---|---|---|
| 入口类 | `SystemClipboardMonitor` | `SystemClipboardMonitor_` |
| 复制之后 | 写回清理好的文字，接着监听 | 写回清理好的文字，然后在事件分发线程上干等 3 秒（这 3 秒里窗口是卡住的），再启动 `txtListener.exe`，把自己关掉 |
| 找不到要启动的 exe 时 | 只影响 F10 | 打印异常，窗口不关，继续监听；之后每复制一次还是会卡 3 秒，再报一次错 |
| 对应的成品 | `txtListener4.exe` | 仓库里没有 |
| 什么时候用 | 平时用这个就行 | 专门对付「用着用着就失效」的土办法：每复制一次就把自己重启一遍（失效的原因见后面），一般用不上 |

另外还有个小坑：`restart` 版源码里重启的目标叫 `txtListener.exe`，`non_Restart` 版按 F10 启动的却是 `txtListener4.exe`，名字没统一。你要是自己重新打包，记得把文件名对上。

## 快捷键

小窗口有焦点的时候按 **F10**，它会启动工作目录下的 exe（普通版启动 `txtListener4.exe`，重启版启动 `txtListener.exe`），然后关掉当前窗口，相当于手动重启一下。

- 这是用 Swing 的 `KeyboardFocusManager` 做的**程序内监听，只有小窗口有焦点时才管用，不是全局热键**。目录名叫「局部按键监听」就是这么来的。窗口没有焦点的时候，按 F10 什么反应都没有。
- F10 认的是 exe 的文件名。如果 exe 被改过名，或者你是从源码运行的（目录里根本没有 exe），按 F10 就只会打印异常，窗口不会关。

## 代码速览

- `SystemClipboardMonitor(.java)`：监听剪贴板的主要逻辑。入口 `main()` 负责创建置顶窗口、注册监听。`lostOwnership()` 一开始会先读一次文字，存进局部变量 `text`，但后面根本没用上；真正拿去处理的，是 `Translater.getSysClipboardText()` 又读了一遍的结果。
- `Translater.java`：读写剪贴板的工具类。主流程其实只用了两个方法：
  - `getSysClipboardText()`：读剪贴板里的文字，剪贴板里不是文字就返回空字符串；
  - `fomart(String)`：把连续空白压成一个空格。名字是 `format` 拼错了，源码里就是这么写的。
  - `setSysClipboardText(String)` 没有被调用。主流程是直接用 `clipboard.setContents(tmp, this)` 写回的；`setSysClipboardText` 传进去的“主人”是 `null`，要是换成它，程序就收不到下一次剪贴板变化的通知了。
  - 剩下那些读写剪贴板图片、把 RTF 导出到 `d:\test.rtf` 的方法，也都没有被调用，当它们不存在就好。

## 已知的坑

- **所有复制的文字都会被改**：代码、表格这种很依赖格式的内容也不例外。想保留原样，就先把程序关了再复制。另外它写回去的是纯文本，所以从 Word、网页复制的粗体、链接、图文混排，格式全都会丢。
- **复制图片、文件也会被它清掉**：它不管剪贴板里装的是什么。你复制截图、图片或者文件时，它读到的文字是空的，然后就把这个空字符串写回剪贴板，结果原来复制的东西就粘贴不出来了。
- **会悄悄停止监听**：剪贴板正被别的程序占用的时候，`lostOwnership()` 里调用的 `isDataFlavorAvailable`、`getContents`、`setContents` 会抛出 `IllegalStateException`。源码只是 `sleep(1)` 躲一下，并没有捕获这个异常。一旦抛出来，这次处理就中断了，程序也不再是剪贴板的“主人”：窗口还在，但之后复制什么都不会再处理，只能重启程序（或者按 F10）。所谓「用着用着就失效」，就是这么回事。
- **空白处理的几个边界情况**（都用 JDK 实际跑过 `fomart()`）：
  - 多个段落会挤成一行，段落之间的空行也只剩一个空格；
  - 中文换行的地方也会多出一个空格，比如「这是第一行⏎这是第二行」会变成「这是第一行 这是第二行」；
  - 开头和结尾的空白不会被删掉，只会压成一个空格；
  - 不间断空格（U+00A0，PDF 和网页里经常有）和全角空格（U+3000）不算在 `\s` 里，会原样留着。
- 没有构建脚本（Maven/Gradle），也没有自动化测试。`bin/` 里的 `.class` 是当年手动编译的，对比过字节码，跟现在的源码逻辑一样（只是循环语句编译出来的写法不同）。想重新编译的话，直接用源码就行。
- 这是个自用的小工具，没有附开源许可证。想二次分发的话，先联系原作者确认一下。

## 环境信息

- 编译时间：2018 年 9 月（exe 里那个 jar 的文件时间戳是 2018-09-19），2019 年 3 月传到 GitHub
- 语言：Java（字节码版本 51，也就是 Java 7）
- 打包：先用 Eclipse 导出可运行 jar，再用 exe4j 包成 64 位 exe（JAR in EXE 模式）
- 运行要求：exe 需要 64 位的 Java 7～8；源码用新版 JDK 也能编译
- 平台：Windows。源码换到别的带桌面环境的系统上也能运行，只是在 Windows 上体验最好
