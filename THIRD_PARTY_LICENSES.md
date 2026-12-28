# Third-Party Licenses

以下仅列出项目中已知的主要依赖；完整依赖清单与准确许可证文本请以 `gradle/libs.versions.toml` 及 `./gradlew dependencies` 输出核实。

| 依赖 | 已知版本 | 许可证 | 备注 |
| --- | --- | --- | --- |
| `org.libtorrent4j:libtorrent4j` | `2.1.0-39` [待核实] | [待核实] | 原生 BT/Magnet 内核 |
| `com.squareup.okhttp3:okhttp` | `4.12.0` [待核实] | [待核实] | HTTP 网络请求 |
| `androidx.room:room-*` | `2.6.1` [待核实] | [待核实] | 本地数据库 |
| Jetpack Compose BOM | `2024.09.00` [待核实] | [待核实] | Android UI |

如发现任何许可证与仓库现有 `LICENSE` 存在冲突，请在 Issue 中提出并暂停发布相关版本。