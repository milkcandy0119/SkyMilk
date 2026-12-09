# Better Inventory

[English](README_EN.md) | 繁體中文

Minecraft Java Edition 26.3 的 Fabric 客戶端模組，提供背包指令快捷、格子鎖定與快捷交換。

## 畫面預覽

**背包快捷按鈕**

![背包兩側的快捷按鈕](docs/screenshots/inventory.png)

**編輯模式：顯示可用格子**

![背包編輯模式](docs/screenshots/edit-mode.png)

**快捷按鈕設定**

![快捷名稱、圖示與指令設定](docs/screenshots/shortcut-editor.png)

**指令建議**

![指令補完建議清單](docs/screenshots/command-suggestions.png)

**SkyBlock 物品搜尋**

![依名稱搜尋 SkyBlock 物品](docs/screenshots/item-search.png)

## 下載與安裝

1. 到 [Releases](https://github.com/milkcandy0119/inventory-button/releases) 下載最新版本的 `better-inventory-<版本>.jar`；不要下載 `-sources.jar`。
2. 安裝 Minecraft Java 版 26.3、Fabric Loader 0.20.1 以上，以及對應 26.3 的 [Fabric API](https://modrinth.com/mod/fabric-api)。
3. 把模組 JAR 和 Fabric API 放進啟動器實例的 `mods` 資料夾。Prism Launcher 可在實例的「編輯 → Mods」加入。
4. 使用 Fabric 26.3 啟動遊戲。更新時請先移除舊版模組 JAR。

## 使用方法

- 打開背包，點擊左下方的 **Edit／編輯**，顯示左右各兩欄、總共 32 個快捷格。
- 左鍵空格新增、左鍵現有按鈕編輯，右鍵刪除會要求確認。拖曳按鈕可移動或交換位置，拖曳時會顯示圖示預覽。
- 編輯名稱、物品 ID 與以 `/` 開頭的指令，按 **Save & Done** 儲存。按 Esc 可取消未儲存的修改。
- 指令與物品欄位提供建議清單，可用方向鍵、Tab、Enter 或滑鼠選擇。指令建議取決於伺服器提供的內容。
- 背包左側快捷格上方的提示模式按鈕可切換只顯示名稱、只顯示指令或兩者皆顯示。設定儲存在實例的 `config/skyblock-shortcuts.json`。

物品圖示支援 Minecraft 物品 ID 與背包中的 SkyBlock 特殊物品 ID。如果實例中有其他 SkyBlock 模組提供的 `skyblock-repo-cache/items.min.json`，可使用該資料庫搜尋 SkyBlock 物品名稱與圖示；沒有資料庫時僅能搜尋註冊物品與背包中的物品。

也可在圖示欄輸入 `username:Notch`，以該玩家的頭顱作為圖示。皮膚由 Minecraft 載入，載入期間或無法取得玩家資料時可能顯示預設頭像；玩家名稱格式錯誤時顯示屏障圖示。

### 物品格鎖定與綁定

預設游標指向有物品的玩家背包格，按一下 `L` 鎖定或解鎖；鎖定格的右上角會顯示紅色像素鎖頭。快捷鍵可在 Minecraft「控制設定」的 Better Inventory 分類中修改。鎖定、解鎖和解除連接都會播放提示音效。

已在隔離單人世界測試鎖定、阻止移動與丟棄、解鎖；格子綁定和交換尚未完成端到端測試，也尚未測試 Hypixel 或其他模組相容性。

按住 `L`，從一格移到另一格後放開，可綁定或解除綁定；其中一格必須是快捷欄，另一格可以是背包格或原版盔甲欄。同一組連接的格子顯示相同顏色，不同組使用不同顏色。Shift 加左鍵點擊其中一格會送出一次原版快捷欄交換操作。格子只能鎖定或綁定其中一種：請先解鎖才能連接；對已連接的任一格按一下 `L` 會解除連接。交換前請清空游標，並確保盔甲格接受該物品。

鎖定的是**格子而不是物品 UUID**，設定按玩家及伺服器保存，但不區分同一伺服器內的 SkyBlock profile。為避免間接移動鎖定格內的物品，有鎖定格時會保守阻擋一般 Shift 快速移動及雙擊收集；已綁定且未鎖定的兩格仍可交換。保護是客戶端功能，無法阻止伺服器或其他模組直接變更物品，也不保證涵蓋所有自訂選單或失線情況。建議先在單人世界以低價值物品測試。

Hypixel 不保證第三方模組安全或合規，並禁止自動化遊戲操作；即使使用單次原版交換，仍不能保證符合伺服器規則。詳見 [Hypixel Allowed Modifications](https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications)。

## 更新紀錄

- **1.6.0** — 專案更名為 Better Inventory；新增物品格鎖定、彩色格子綁定、快捷交換及音效。
- **1.5.0** — 新增 `username:玩家名稱` 格式，支援使用玩家頭顱作為快捷圖示。
- **1.4.1** — 將提示模式按鈕移至背包左側快捷格上方，並將英文 `Command` 縮寫為 `Comm`。
- **1.4.0** — 將編輯和提示顯示設為獨立按鈕；提示可選名稱、指令或兩者並記住選擇。
- **1.3.0** — 新增可用鍵盤或滑鼠選擇的建議清單，並支援從本機 SkyBlock 資料庫搜尋名稱及圖示。
- **1.2.0** — 設定模式支援拖曳預覽、移動和交換快捷；新增指令與物品 ID 建議及 Tab 補完。
- **1.1.0** — 擴充為左右各兩欄、共 32 格，新增背包內選格編輯、右鍵確認刪除及原位保留。
- **1.0.2** — 修正設定畫面重複套用背景模糊導致崩潰。
- **1.0.1** — 修正背包畫面 Mixin 導致遊戲啟動崩潰。
- **1.0.0** — 初版：背包快捷、指令設定與遊戲內編輯畫面。

1.0.0 和 1.0.1 有已知崩潰問題，建議使用最新版本。以上 commit 由當時保留的來源 JAR 回溯重建，提交時間不代表當時開發時間。

## 開發與建置

使用 JDK 25，在專案目錄執行 `./gradlew.bat build`，成品位於 `build/libs/`。專案使用 Fabric Loom，首次建置需要下載依賴。

此專案並非 Minecraft、Mojang、Hypixel 或 Fabric 官方產品。
