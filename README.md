# Better Inventory

[English](README_EN.md) | 繁體中文

## 功能

- 在背包兩側新增最多 32 個可自訂的指令快捷按鈕。
- 自訂按鈕名稱、圖示和指令，支援拖曳移動、刪除確認及提示文字顯示方式。
- 提供指令補完、Minecraft 物品和 SkyBlock 物品名稱搜尋，並支援使用玩家頭顱作為圖示。
- 鎖定玩家背包格，防止移動或丟棄；可綁定快捷欄與背包／原版盔甲欄，快速交換物品。
- 實驗功能：可開啟模組設定，並拖曳調整寵物資訊的位置。

## 使用方法

1. 安裝 Minecraft Java 版 26.3、Fabric Loader 0.20.1 以上及對應 26.3 的 [Fabric API](https://modrinth.com/mod/fabric-api)。
2. 從 [Releases](https://github.com/milkcandy0119/better_inventory/releases) 下載最新的 `better-inventory-<版本>.jar`，連同 Fabric API 放入實例的 `mods` 資料夾。不要使用 `-sources.jar`，更新時先移除舊版 JAR。
3. 開啟背包，點擊 **Edit／編輯**：左鍵空格新增快捷、左鍵現有按鈕編輯、右鍵刪除、拖曳可移動或交換位置。設定好名稱、圖示與以 `/` 開頭的指令後按 **Save & Done**。
4. 圖示欄可輸入 Minecraft 物品 ID、SkyBlock 物品 ID，或 `username:Notch` 這類玩家名稱。若實例有 `skyblock-repo-cache/items.min.json`，也可搜尋其中的 SkyBlock 物品名稱；否則僅能搜尋註冊物品與背包中的物品。指令建議取決於伺服器提供的內容。
5. 游標指向有物品的玩家背包格，按 `L` 鎖定或解鎖；按住 `L` 從一格移到另一格再放開可建立綁定，按一下已綁定的格子可解除連接。快捷鍵可在控制設定的 **Better Inventory** 分類修改。
6. 按 `B` 或透過 Mod Menu 的 Better Inventory 設定按鈕開啟模組設定，可開關寵物資訊、背包快捷、物品鎖與交換，進入畫面配置後拖曳預覽調整位置，將游標放在預覽上滾動滾輪可縮放；快捷鍵可在控制設定修改。於 Hypixel 開啟 `/pets` 選單並切換至目前寵物所在頁面，讀取名稱、等級、升級進度與攜帶道具。當 Tab 清單顯示 Pet 區塊時，可依伺服器提供的資料更新寵物、道具與經驗；更新速度取決於伺服器。可開啟寵物選單讀取實際圖示及詳細資料；若本機有 `skyblock-repo-cache/pets.min.json`，未讀取選單時可顯示基本頭像。未提供的資料會顯示未知，快照五分鐘後失效。
7. 綁定需包含一格快捷欄，另一格可為背包格或原版盔甲格。Shift＋左鍵點擊任一綁定格可交換；兩格必須解鎖、游標必須是空的，且裝備欄必須接受該物品。

鎖定的是**格子，不是物品 UUID**；同一格不能同時鎖定與綁定。設定按玩家及伺服器保存，但不區分同伺服器內的 SkyBlock profile。未鎖定格可使用 Shift 快速移動；如果可能將物品移入鎖定格則會阻擋。只要有鎖定格，雙擊收集仍會被阻擋。客戶端保護無法阻止伺服器或其他模組直接變更物品。

鎖定、移動與丟棄保護已在隔離單人世界測試；格子綁定、交換及其他模組相容性尚未完成端到端驗證，建議先用低價值物品測試。使用模組須遵守 [Hypixel 模組規範](https://support.hypixel.net/hc/en-us/articles/6472550754962-Hypixel-Allowed-Modifications)。

## 畫面預覽

**背包快捷按鈕**

![背包兩側的快捷按鈕](docs/screenshots/inventory.png)

**編輯模式**

![背包編輯模式](docs/screenshots/edit-mode.png)

**快捷按鈕設定**

![快捷名稱、圖示與指令設定](docs/screenshots/shortcut-editor.png)

**指令建議**

![指令補完建議清單](docs/screenshots/command-suggestions.png)

**SkyBlock 物品搜尋**

![依名稱搜尋 SkyBlock 物品](docs/screenshots/item-search.png)

## 更新紀錄

- **1.7.0 開發版** — 新增模組設定與各功能開關、Mod Menu 入口、可拖曳與滾輪縮放的畫面配置及寵物資訊；尚待 Hypixel 實測。

- **1.6.1** — 修正有鎖定格時，未鎖定格無法使用 Shift 快速移動。
- **1.6.0** — 更名為 Better Inventory；新增格子鎖定、彩色格子綁定、快捷交換與音效。
- **1.5.0** — 支援以 `username:玩家名稱` 顯示玩家頭顱圖示。
- **1.4.1** — 調整提示模式按鈕的位置與英文標籤。
- **1.4.0** — 分開編輯和提示顯示按鈕，並可儲存提示模式。
- **1.3.0** — 新增可選擇的建議清單及 SkyBlock 物品名稱搜尋。
- **1.2.0** — 新增快捷按鈕拖曳及指令、物品 ID 補完。
- **1.1.0** — 擴充為 32 格，新增背包內編輯及刪除確認。
- **1.0.2** — 修正設定畫面重複模糊導致崩潰。
- **1.0.1** — 修正背包畫面 Mixin 導致啟動崩潰。
- **1.0.0** — 初版：背包指令快捷及編輯畫面。

1.0.0 和 1.0.1 有已知崩潰問題，建議使用最新版本。
