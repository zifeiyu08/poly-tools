# 多项式工具（Android）

一个本地离线 App：
- 输入多个多项式，求最大公因式
- 输入一个多项式，在有理数域内完全因式分解
- 界面带数学符号工具栏（x、x²、x³、^、+、−、×、÷、(、)、√、=、1/2、退格、清空）

## 得到 APK

1. 在 GitHub 新建仓库（Private 即可），例如 `zifeiyu-poly`。
2. 把本文件夹全部内容上传到仓库根目录（网页拖拽）。
3. `.github` 若没传上去：仓库页 → Add file → Create new file，文件名
   `.github/workflows/build.yml`，把本文件末尾配置粘进去，提交。
4. 打开 Actions 等 `Build APK` 跑完（首次较慢）。
5. 点进运行 → 页面底部 Artifacts → 下载 `poly-apk` → 解压得到 `app-debug.apk`。
6. 传到手机安装。

## 使用说明

- 输入示例：`x^3 - 3x + 2`、`(x-1)(x+2)^2`、`1/2 x^2 - 0.5`、`√9 x^2 - 1`、`f(x)=x^2-1`
- 支持：整数/分数/小数系数、`+ - * / ^`、括号、隐式乘法（`2x`、`(x-1)(x+1)`）、`√`（根号内需是完全平方的有理数）
- 最大公因式：结果首一化（如 `x - 1/2`）
- 因式分解：完全分解到有理数域不可约因子，如 `2·(x - 1)^2·(x + 2)`
- 次数限制：最大公因式每式 30 次；因式分解 10 次

## 备用：build.yml

```yaml
name: Build APK

on:
  push:
    branches: [ main ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - uses: actions/checkout@v4

      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Install Gradle
        run: |
          wget -q https://services.gradle.org/distributions/gradle-8.7-bin.zip -O /tmp/g.zip
          unzip -q /tmp/g.zip -d $HOME
          echo "$HOME/gradle-8.7/bin" >> $GITHUB_PATH

      - name: Test
        run: gradle testDebugUnitTest --no-daemon --stacktrace

      - name: Build debug APK
        run: gradle assembleDebug --no-daemon --stacktrace

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: poly-apk
          path: app/build/outputs/apk/debug/app-debug.apk
```
