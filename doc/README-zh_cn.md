> 机器翻译或 AI 编写，部分词汇可能不符合游戏内表述。

<div align="center">

![img](img.png)

## 静谧四季：倾轴观天

![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-green)
![Loader](https://img.shields.io/badge/Forge-47.4.20-orange)
![License](https://img.shields.io/badge/License-LGPLv3+-yellow)
![Serene Seasons](https://img.shields.io/badge/Serene%20Seasons-9+-lime)
![Oculus](https://img.shields.io/badge/Oculus-1.7+-magenta)

[Click to read in English.](README-en_us.md)

</div>

---

## 简介

此模组添加了更加真实的天体运行规律，可以基于玩家设定的观察纬度位置和地轴倾角，根据当前季节和时间，尽量真实地模拟天体在天球上的轨迹。

例如：

- 冬季的太阳会比夏季更低，而且更加偏南（北半球）或偏北（南半球），夜晚的时长也比白天的时长更长。
- 在设定纬度足够高时，你也可以看到极昼和极夜现象，这也会给生存带来便利或挑战。

## [教程](tutorial-zh_cn.md)

## 兼容性

- 此模组使用 Forge 47.4.20 与 Minecraft 1.20.1 编写；
- 必须依赖 Serene Seasons 9 及以上版本；
- 可选依赖 Oculus 1.7 及以上版本；
- 版本相近的相关依赖项虽然理应能够正常运行，但不保证能避免一切严重问题；
- 暂时没有发现不兼容模组。

## 构建

1. 使用 Git 克隆此仓库或下载源代码解压
2. 使用 IntelliJ IDEA（或其他 Java 编辑器）打开
3. 导入完成后，运行

```bash
gradlew build
```

4. 项目生成的 `build` 目录下，可以找到生成的 Jar。

## 贡献

本项目尊重任何人的任何偏好，允许各种代码风格的 Pull Request，也支持使用各种语言发起 Issue 或 Discussion。
只要不造成阅读或交流上的困难或其他不顺，本项目始终欢迎大家友善地交流！

## 版权

- 本项目轻微修改，并内置了光影包 [E-LITE Shaders](https://github.com/EntokitoDezonze/E-LITE-shaders)
  其上游项目为 [MakeUp - UltraFast](https://github.com/javiergcim/MakeUpUltraFast)。
  光影包的著作权归原作者或/及其团队所有。
    - 更改内容不在此项目的 Git 历史中，具体更改详见 [e-lite_shaders.diff](e-lite_shaders.diff)。
- 本项目使用与光影包相同的 GNU 宽松通用公共许可证第三版及更高版本开源，详情请阅读 [LICENSE](LICENSE) 文件。
- 对于模组和整合包作者，除许可证规定的行为外，您可以按规定，自由地将此模组放入您的整合包中，亦可以用于辅助整合包或模组的设计。

## AI 提示

本项目很多关于三角函数的数学推理和文字解释部分使用 AI 完成，考虑到周期性质的反直觉性，部分代码注释可能会略显繁琐，亦可能略显简陋。
如您对于此模组中某些文字描述表示困惑，还希望您能理解，另外如果您对本项目的语言表述上有任何想法，我将不胜感激。

<span style="color: rgba(255,255,255,0.1)">~~数学基础课学了一年怎么感觉跟什么没学过一样இдஇ~~</span>
