# 插件安装指南

本文档介绍如何将 Prometheus 插件安装到 Jenkins 服务器上。

## 前置要求

- Jenkins 2.479 或更高版本
- Java 17 或更高版本

## 安装方法

### 方法 1：通过 Jenkins 管理界面上传（推荐）

这是最简单且推荐的安装方法，无需停止 Jenkins 服务。

#### 步骤：

1. **登录 Jenkins 服务器**
   - 使用管理员账号登录 Jenkins Web 界面

2. **进入插件管理页面**
   - 点击左侧菜单 **Manage Jenkins**（管理 Jenkins）
   - 选择 **Manage Plugins**（管理插件）

3. **上传插件**
   - 切换到 **Advanced**（高级）标签页
   - 在 **Upload Plugin**（上传插件）部分
   - 点击 **Choose File**（选择文件）或 **浏览** 按钮
   - 选择编译好的插件文件：`prometheus.hpi`
   - 点击 **Upload**（上传）按钮

4. **等待安装完成**
   - Jenkins 会自动安装插件
   - 安装完成后会显示成功消息
   - 如果提示需要重启，点击 **Restart Jenkins when installation is complete and no jobs are running**（安装完成后且没有任务运行时重启 Jenkins）

5. **验证安装**
   - 重启后，进入 **Manage Jenkins** → **Configure System**
   - 如果能看到 **Prometheus** 配置部分，说明安装成功

---

### 方法 2：手动复制到 plugins 目录

如果你有服务器文件系统访问权限，可以使用此方法。

#### 步骤：

1. **找到 Jenkins 的 plugins 目录**
   
   根据你的 Jenkins 安装方式，plugins 目录通常在以下位置之一：
   - **Linux/macOS**: `~/.jenkins/plugins/` 或 `/var/lib/jenkins/plugins/`
   - **Windows**: `C:\Users\<用户名>\.jenkins\plugins\` 或 `C:\Program Files\Jenkins\plugins\`
   - **Docker**: `/var/jenkins_home/plugins/`

2. **停止 Jenkins 服务**
   
   ```bash
   # Linux (systemd)
   sudo systemctl stop jenkins
   
   # macOS (Homebrew)
   brew services stop jenkins
   
   # Windows (服务管理器)
   # 在服务管理器中停止 Jenkins 服务
   ```

3. **复制插件文件**
   
   ```bash
   # 复制插件文件到 plugins 目录
   cp prometheus.hpi <JENKINS_HOME>/plugins/
   
   # 例如：
   cp prometheus.hpi ~/.jenkins/plugins/
   ```

4. **启动 Jenkins 服务**
   
   ```bash
   # Linux (systemd)
   sudo systemctl start jenkins
   
   # macOS (Homebrew)
   brew services start jenkins
   
   # Windows (服务管理器)
   # 在服务管理器中启动 Jenkins 服务
   ```

5. **验证安装**
   - 等待 Jenkins 启动完成
   - 登录 Jenkins Web 界面
   - 进入 **Manage Jenkins** → **Configure System**
   - 如果能看到 **Prometheus** 配置部分，说明安装成功

---

### 方法 3：使用 SCP 上传到远程服务器

如果 Jenkins 运行在远程服务器上，可以使用 SCP 上传插件文件。

#### 步骤：

1. **上传插件文件到远程服务器**
   
   ```bash
   # 使用 SCP 命令上传
   scp prometheus.hpi user@jenkins-server:/tmp/
   
   # 例如：
   scp prometheus.hpi admin@192.168.1.100:/tmp/
   ```

2. **SSH 登录到服务器**
   
   ```bash
   ssh user@jenkins-server
   ```

3. **停止 Jenkins 并复制文件**
   
   ```bash
   # 停止 Jenkins
   sudo systemctl stop jenkins
   
   # 复制插件文件到 plugins 目录
   sudo cp /tmp/prometheus.hpi /var/lib/jenkins/plugins/
   
   # 设置正确的权限（如果需要）
   sudo chown jenkins:jenkins /var/lib/jenkins/plugins/prometheus.hpi
   ```

4. **启动 Jenkins**
   
   ```bash
   sudo systemctl start jenkins
   ```

5. **验证安装**
   - 等待 Jenkins 启动完成
   - 登录 Jenkins Web 界面验证

---

## 编译插件

如果你需要从源码编译插件，可以使用以下命令：

```bash
# 克隆仓库
git clone https://github.com/jackwhich/prometheus-plugin.git
cd prometheus-plugin

# 切换到功能分支（如果需要）
git checkout feature/error-console-keywords

# 编译插件
mvn clean package -DskipTests

# 或者只生成 HPI 文件
mvn hpi:hpi -DskipTests
```

编译完成后，插件文件位于：`target/prometheus.hpi`

---

## 配置插件

安装完成后，需要配置插件：

1. **进入配置页面**
   - 点击 **Manage Jenkins** → **Configure System**

2. **找到 Prometheus 配置部分**
   - 滚动页面找到 **Prometheus** 配置区域

3. **配置 ERROR console keywords（可选）**
   - 在 **ERROR console keywords** 字段输入错误关键字
   - 多个关键字用逗号分隔，例如：`ERROR: Kafka connection error, OutOfMemoryError`
   - 当构建失败且日志中包含这些关键字时，指标会被写入并包含 `error_type` 标签

4. **其他配置选项**
   - 根据需要配置其他选项（路径、命名空间、收集周期等）

5. **保存配置**
   - 点击页面底部的 **Save**（保存）按钮

---

## 验证安装

### 1. 检查插件是否加载

- 进入 **Manage Jenkins** → **Manage Plugins** → **Installed**（已安装）
- 搜索 "prometheus"
- 应该能看到 "Prometheus metrics plugin" 已安装

### 2. 访问 Prometheus 端点

在浏览器中访问：
```
http://your-jenkins-server:port/jenkins/prometheus/
```

如果能看到 Prometheus 格式的指标输出，说明插件工作正常。

### 3. 检查指标

在 Prometheus 端点中搜索以下指标：
- `prometheus_jenkins_builds_duration_milliseconds_summary_count`
- 如果配置了 ERROR console keywords，应该能看到包含 `error_type` 标签的指标

---

## 故障排查

### 插件未显示在配置页面

1. **检查 Jenkins 日志**
   - 进入 **Manage Jenkins** → **System Log**
   - 查看是否有插件相关的错误信息

2. **检查插件文件权限**
   - 确保插件文件有正确的读取权限
   - Linux/macOS: `chmod 644 prometheus.hpi`

3. **重新安装插件**
   - 卸载现有插件
   - 删除 `plugins/prometheus.hpi` 和 `plugins/prometheus/` 目录
   - 重新安装

### 指标未显示

1. **检查配置**
   - 确认插件配置已保存
   - 检查 ERROR console keywords 配置（如果使用）

2. **检查收集周期**
   - 默认收集周期是 120 秒
   - 等待一个收集周期后再检查指标

3. **检查构建状态**
   - 确保有失败的构建（如果配置了关键字过滤）
   - 确保构建日志包含配置的关键字

---

## 卸载插件

如果需要卸载插件：

1. **通过 Web 界面卸载**
   - **Manage Jenkins** → **Manage Plugins** → **Installed**
   - 找到 "Prometheus metrics plugin"
   - 点击 **Uninstall**（卸载）按钮

2. **手动卸载**
   - 停止 Jenkins
   - 删除 `plugins/prometheus.hpi`
   - 删除 `plugins/prometheus/` 目录
   - 重启 Jenkins

---

## 相关文档

- [配置文档](configuration/configuration.md)
- [指标文档](metrics/index.md)
- [GitHub 仓库](https://github.com/jackwhich/prometheus-plugin)
