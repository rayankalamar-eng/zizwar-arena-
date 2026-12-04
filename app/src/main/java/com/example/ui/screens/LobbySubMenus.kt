package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.PersistedPlayerProfile
import com.example.i18n.LocalizedStrings
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun LobbySubMenuModal(
    tab: LobbyTab,
    profile: PersistedPlayerProfile,
    language: AppLanguage,
    strings: LocalizedStrings,
    luckResult: String?,
    onClose: () -> Unit,
    onSelectHero: (HeroDefinition) -> Unit,
    onSelectWeapon: (String) -> Unit,
    onEquipOrBuySkin: (String, WeaponSkin) -> Unit,
    onSelectOrBuyVehicle: (VehicleDefinition) -> Unit,
    onSelectMap: (IslandMapId) -> Unit,
    onClaimMission: (MissionItem) -> Unit,
    onBuyStoreItem: (StoreItem) -> Unit,
    onSpinLuckRoyale: () -> Unit,
    onClearLuckResult: () -> Unit,
    onTriggerEmote: (String) -> Unit,
    onSelectOrBuyParachute: (ParachuteSkin) -> Unit,
    onSelectOrBuyPet: (PetDefinition) -> Unit,
    onUpdateGunsmithAttachment: (String, (WeaponGunsmithLoadout) -> WeaponGunsmithLoadout) -> Unit = { _, _ -> }
) {
    val isAr = language == AppLanguage.ARABIC
    val title = when (tab) {
        LobbyTab.STORE -> strings.store
        LobbyTab.LUCK_ROYALE -> strings.luckRoyale
        LobbyTab.MISSIONS -> strings.missions
        LobbyTab.EVENTS -> strings.events
        LobbyTab.VAULT -> strings.vault
        LobbyTab.ARMORY -> strings.armory
        LobbyTab.GARAGE -> strings.garage
        LobbyTab.MAPS -> strings.maps
        LobbyTab.MAIL -> strings.mail
        LobbyTab.NONE -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArenaObsidian.copy(alpha = 0.88f))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(CutCornerShape(14.dp))
                .background(Color(0xF00B111E))
                .border(1.5.dp, ArenaCyan.copy(alpha = 0.65f), CutCornerShape(14.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, color = ArenaGoldBright, style = MaterialTheme.typography.headlineLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CurrencyPill(strings.gold, profile.gold, ArenaGoldBright, Icons.Filled.MonetizationOn)
                    CurrencyPill(strings.diamonds, profile.diamonds, ArenaCyan, Icons.Filled.Diamond)
                    IconButton(onClick = onClose, modifier = Modifier.testTag("close_submenu_button")) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, tint = ArenaWhite)
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (tab) {
                    LobbyTab.VAULT -> VaultHeroesTab(profile, isAr, strings, onSelectHero, onTriggerEmote, onSelectOrBuyParachute, onSelectOrBuyPet)
                    LobbyTab.ARMORY -> ArmoryWeaponsTab(profile, isAr, strings, onSelectWeapon, onEquipOrBuySkin, onUpdateGunsmithAttachment)
                    LobbyTab.GARAGE -> GarageVehiclesTab(profile, isAr, strings, onSelectOrBuyVehicle)
                    LobbyTab.MAPS -> MapSelectorTab(profile, language, strings, onSelectMap)
                    LobbyTab.STORE -> StoreTab(profile, isAr, strings, onBuyStoreItem)
                    LobbyTab.LUCK_ROYALE -> LuckRoyaleTab(strings, luckResult, onSpinLuckRoyale, onClearLuckResult)
                    LobbyTab.MISSIONS -> MissionsTab(profile, isAr, strings, onClaimMission)
                    LobbyTab.EVENTS -> EventsTab(isAr, strings)
                    LobbyTab.MAIL -> MailTab(isAr)
                    LobbyTab.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun VaultHeroesTab(
    profile: PersistedPlayerProfile,
    isAr: Boolean,
    strings: LocalizedStrings,
    onSelectHero: (HeroDefinition) -> Unit,
    onTriggerEmote: (String) -> Unit,
    onSelectOrBuyParachute: (ParachuteSkin) -> Unit,
    onSelectOrBuyPet: (PetDefinition) -> Unit
) {
    var vaultSubTab by remember { mutableIntStateOf(0) } // 0=Heroes, 1=Pets, 2=Parachutes

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Vault Sub-Tabs + Emotes strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val subTabs = listOf(
                    strings.selectHero,
                    strings.petsTitle,
                    strings.parachutesTitle
                )
                subTabs.forEachIndexed { idx, label ->
                    val sel = vaultSubTab == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) ArenaGold.copy(alpha = 0.25f) else ArenaSurfaceElevated)
                            .border(1.dp, if (sel) ArenaGoldBright else ArenaCardBorder, RoundedCornerShape(8.dp))
                            .clickable { vaultSubTab = idx }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("vault_subtab_$idx")
                    ) {
                        Text(label, color = if (sel) ArenaGoldBright else ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (isAr) "الرقصات:" else "EMOTES:", color = ArenaGold, style = MaterialTheme.typography.labelLarge)
                GameCatalogs.emotes.forEach { em ->
                    val sel = profile.selectedEmoteId == em.id
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) ArenaCyan.copy(alpha = 0.22f) else ArenaSurfaceElevated)
                            .border(1.dp, if (sel) ArenaCyan else ArenaCardBorder, RoundedCornerShape(8.dp))
                            .clickable { onTriggerEmote(em.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (isAr) em.nameAr else em.nameEn, color = ArenaWhite, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }

        when (vaultSubTab) {
            0 -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 250.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(GameCatalogs.heroes) { hero ->
                    val unlocked = hero.id in profile.unlockedHeroIds
                    val equipped = hero.id == profile.selectedHeroId
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ArenaSurfaceElevated)
                            .border(1.5.dp, if (equipped) ArenaGoldBright else hero.rarity.color.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(Color(hero.primaryColorHex)))
                                Text(hero.name, color = ArenaWhite, style = MaterialTheme.typography.titleMedium)
                            }
                            RarityBadge(hero.rarity)
                        }
                        Text(if (isAr) hero.role.labelAr else hero.role.labelEn, color = ArenaMuted, fontSize = 12.sp)
                        StatBar("ATK", hero.atk, ArenaCrimson)
                        StatBar("SPD", hero.spd, ArenaCyan)
                        StatBar("DEF", hero.def, ArenaGold)
                        StatBar("SUP", hero.sup, ArenaEmerald)
                        Text("${hero.activeName}: ${if (isAr) hero.activeDescAr else hero.activeDescEn}", color = ArenaCyan, fontSize = 12.sp)
                        Text("Passive: ${if (isAr) hero.passiveDescAr else hero.passiveDescEn}", color = ArenaMuted, fontSize = 12.sp)

                        GoldEsportsButton(
                            text = when {
                                equipped -> strings.equipped
                                unlocked -> strings.equip
                                else -> "${strings.unlock} (${hero.priceGold} G)"
                            },
                            enabled = !equipped && (unlocked || profile.gold >= hero.priceGold),
                            onClick = { onSelectHero(hero) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            testTag = "hero_btn_${hero.id}"
                        )
                    }
                }
            }
            1 -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 260.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(GameCatalogs.pets) { pet ->
                    val unlocked = pet.id in profile.unlockedPetIds
                    val equipped = pet.id == profile.selectedPetId
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ArenaSurfaceElevated)
                            .border(1.5.dp, if (equipped) ArenaGoldBright else Color(pet.bodyColorHex), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Pets, contentDescription = null, tint = Color(pet.bodyColorHex), modifier = Modifier.size(20.dp))
                                Text(if (isAr) pet.nameAr else pet.nameEn, color = ArenaWhite, style = MaterialTheme.typography.titleMedium)
                            }
                            Box(modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(Color(pet.accentColorHex)))
                        }
                        Text(if (isAr) pet.perkTitleAr else pet.perkTitleEn, color = ArenaCyan, fontSize = 12.sp)
                        GoldEsportsButton(
                            text = when {
                                equipped -> strings.equipped
                                unlocked -> strings.equip
                                else -> "${strings.unlock} (${pet.priceGold} G)"
                            },
                            enabled = !equipped && (unlocked || profile.gold >= pet.priceGold),
                            onClick = { onSelectOrBuyPet(pet) },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            testTag = "pet_btn_${pet.id}"
                        )
                    }
                }
            }
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 240.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(GameCatalogs.parachutes) { para ->
                    val unlocked = para.id in profile.unlockedParachuteIds
                    val equipped = para.id == profile.selectedParachuteId
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ArenaSurfaceElevated)
                            .border(1.5.dp, if (equipped) ArenaGoldBright else Color(para.primaryColorHex), RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (isAr) para.nameAr else para.nameEn, color = ArenaWhite, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(Color(para.primaryColorHex)))
                                Box(modifier = Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(Color(para.accentColorHex)))
                            }
                        }
                        GoldEsportsButton(
                            text = when {
                                equipped -> strings.equipped
                                unlocked -> strings.equip
                                else -> "${strings.unlock} (${para.priceGold} G)"
                            },
                            enabled = !equipped && (unlocked || profile.gold >= para.priceGold),
                            onClick = { onSelectOrBuyParachute(para) },
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            testTag = "para_btn_${para.id}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArmoryWeaponsTab(
    profile: PersistedPlayerProfile,
    isAr: Boolean,
    strings: LocalizedStrings,
    onSelectWeapon: (String) -> Unit,
    onEquipOrBuySkin: (String, WeaponSkin) -> Unit,
    onUpdateGunsmithAttachment: (String, (WeaponGunsmithLoadout) -> WeaponGunsmithLoadout) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(GameCatalogs.weapons) { w ->
            val isMain = profile.selectedWeaponId == w.id
            val equippedSkinId = profile.equippedSkins[w.id] ?: w.skins.first().id
            val loadout = profile.gunsmithLoadouts[w.id] ?: WeaponGunsmithLoadout()
            val effMag = w.magSize + loadout.mag.extraAmmo
            val effRange = (w.range + loadout.muzzle.rangeBonus).toInt()
            val effZoom = (w.maxScopeZoom + loadout.optic.zoomBonus).coerceAtMost(8)
            val effRecoil = (w.recoil * loadout.muzzle.recoilFactor * loadout.grip.recoilFactor)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceElevated)
                    .border(1.5.dp, if (isMain) ArenaGoldBright else ArenaCardBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("${w.name} (${w.category.name})", color = ArenaWhite, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "DMG ${w.damage} • MAG $effMag • RNG ${effRange}m • ${effZoom}X • RCL ${(effRecoil * 100).toInt()}%",
                            color = ArenaCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    GoldEsportsButton(
                        text = if (isMain) strings.equipped else strings.equip,
                        enabled = !isMain,
                        onClick = { onSelectWeapon(w.id) },
                        modifier = Modifier.height(48.dp)
                    )
                }

                // Weapon Skins Row
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    w.skins.forEach { skin ->
                        val owned = skin.id in profile.unlockedSkinIds
                        val skinEq = equippedSkinId == skin.id
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ArenaObsidian)
                                .border(1.dp, if (skinEq) ArenaGoldBright else Color(skin.colorHex), RoundedCornerShape(8.dp))
                                .clickable { onEquipOrBuySkin(w.id, skin) }
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(Color(skin.colorHex)))
                                Text(skin.name, color = ArenaWhite, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(
                                text = when {
                                    skinEq -> strings.equipped
                                    owned -> strings.equip
                                    else -> "${skin.priceDiamonds} 💎 • ${if (isAr) "مظهر فقط" else "Cosmetic"}"
                                },
                                color = if (skinEq) ArenaGoldBright else ArenaCyan,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Gunsmith Tactical Attachments Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(ArenaObsidian.copy(alpha = 0.85f))
                        .border(1.dp, ArenaCyan.copy(alpha = 0.38f), RoundedCornerShape(9.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        NeonOnlineIcon("icon_wrench", Icons.Filled.Build, null, ArenaGoldBright, Modifier.size(14.dp), glow = false)
                        Text(strings.gunsmithTitle, color = ArenaGoldBright, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }

                    GunsmithSlotRow(
                        slotLabel = if (isAr) "الفوهة" else "MUZZLE",
                        options = MuzzleAttachment.entries,
                        selected = loadout.muzzle,
                        labelOf = { if (isAr) it.labelAr else it.labelEn },
                        onSelect = { m -> onUpdateGunsmithAttachment(w.id) { it.copy(muzzle = m) } }
                    )
                    GunsmithSlotRow(
                        slotLabel = if (isAr) "المنظار" else "OPTIC",
                        options = OpticAttachment.entries,
                        selected = loadout.optic,
                        labelOf = { if (isAr) it.labelAr else it.labelEn },
                        onSelect = { o -> onUpdateGunsmithAttachment(w.id) { it.copy(optic = o) } }
                    )
                    GunsmithSlotRow(
                        slotLabel = if (isAr) "المخزن" else "MAG",
                        options = MagAttachment.entries,
                        selected = loadout.mag,
                        labelOf = { if (isAr) it.labelAr else it.labelEn },
                        onSelect = { mg -> onUpdateGunsmithAttachment(w.id) { it.copy(mag = mg) } }
                    )
                    GunsmithSlotRow(
                        slotLabel = if (isAr) "المقبض" else "GRIP",
                        options = GripAttachment.entries,
                        selected = loadout.grip,
                        labelOf = { if (isAr) it.labelAr else it.labelEn },
                        onSelect = { g -> onUpdateGunsmithAttachment(w.id) { it.copy(grip = g) } }
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> GunsmithSlotRow(
    slotLabel: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = slotLabel,
            color = ArenaMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.width(68.dp),
            maxLines = 1
        )
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            options.forEach { opt ->
                val isSel = opt == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSel) ArenaCyan.copy(alpha = 0.24f) else ArenaSurface)
                        .border(1.dp, if (isSel) ArenaCyan else ArenaCardBorder, RoundedCornerShape(6.dp))
                        .clickable { onSelect(opt) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelOf(opt),
                        color = if (isSel) ArenaCyan else ArenaWhite,
                        fontSize = 12.sp,
                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GarageVehiclesTab(
    profile: PersistedPlayerProfile,
    isAr: Boolean,
    strings: LocalizedStrings,
    onSelectOrBuyVehicle: (VehicleDefinition) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 280.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(GameCatalogs.vehicles) { v ->
            val owned = v.id in profile.unlockedVehicleIds
            val equipped = profile.selectedVehicleId == v.id
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceElevated)
                    .border(1.5.dp, if (equipped) ArenaGoldBright else Color(v.bodyColorHex), RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) v.nameAr else v.name, color = ArenaWhite, style = MaterialTheme.typography.titleMedium)
                    Box(modifier = Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(Color(v.bodyColorHex)))
                }
                Text("${v.typeLabel} • ${v.topSpeedKmh} km/h", color = ArenaGoldBright, style = MaterialTheme.typography.labelLarge)
                Text(if (isAr) v.perkAr else v.perkEn, color = ArenaCyan, fontSize = 12.sp)
                StatBar("SPD", ((v.topSpeedKmh / 180f) * 100).toInt(), ArenaCrimson)
                StatBar("ARM", ((v.maxArmor / 800f) * 100).toInt(), ArenaEmerald)
                GoldEsportsButton(
                    text = when {
                        equipped -> strings.equipped
                        owned -> strings.equip
                        else -> "${strings.unlock} (${v.priceGold} G)"
                    },
                    enabled = !equipped && (owned || profile.gold >= v.priceGold),
                    onClick = { onSelectOrBuyVehicle(v) },
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                )
            }
        }
    }
}

@Composable
private fun MapSelectorTab(
    profile: PersistedPlayerProfile,
    language: AppLanguage,
    strings: LocalizedStrings,
    onSelectMap: (IslandMapId) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(IslandMapId.entries) { m ->
            val selected = profile.selectedMapId == m
            val title = when (language) {
                AppLanguage.ARABIC -> m.titleAr
                AppLanguage.ENGLISH -> m.titleEn
            }
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(ArenaSurfaceElevated)
                    .border(2.dp, if (selected) ArenaGoldBright else Color(m.accentHex).copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .clickable { onSelectMap(m) }
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(title, color = ArenaWhite, style = MaterialTheme.typography.headlineMedium)
                    Box(modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)).background(Color(m.accentHex)))
                }
                Text(if (language == AppLanguage.ARABIC) m.descAr else m.descEn, color = ArenaMuted, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = if (selected) strings.equipped else strings.equip,
                    color = if (selected) ArenaGoldBright else ArenaCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun StoreTab(
    profile: PersistedPlayerProfile,
    isAr: Boolean,
    strings: LocalizedStrings,
    onBuy: (StoreItem) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 230.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(GameCatalogs.storeItems) { item ->
            val alreadyOwned = (item.heroId != null && item.heroId in profile.unlockedHeroIds) ||
                (item.skinId != null && item.skinId in profile.unlockedSkinIds) ||
                (item.vehicleId != null && item.vehicleId in profile.unlockedVehicleIds) ||
                (item.emoteId != null && item.emoteId in profile.unlockedEmoteIds)
            val canAfford = profile.gold >= item.priceGold && profile.diamonds >= item.priceDiamonds
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceElevated)
                    .border(1.dp, item.rarity.color.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(item.category, color = ArenaMuted, fontSize = 12.sp)
                    RarityBadge(item.rarity)
                }
                Text(if (isAr) item.nameAr else item.nameEn, color = ArenaWhite, style = MaterialTheme.typography.titleMedium)
                val priceText = if (item.priceDiamonds > 0) "${item.priceDiamonds} 💎" else "${item.priceGold} 🪙"
                GoldEsportsButton(
                    text = if (alreadyOwned) strings.claimed else priceText,
                    enabled = !alreadyOwned && canAfford,
                    onClick = { onBuy(item) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                )
            }
        }
    }
}

@Composable
private fun LuckRoyaleTab(
    strings: LocalizedStrings,
    luckResult: String?,
    onSpin: () -> Unit,
    onClearResult: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_luck_royale),
            contentDescription = strings.luckRoyale,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("MYTHIC ROYALE CRATE", color = ArenaGoldBright, style = MaterialTheme.typography.headlineMedium)
            Text("Win PHANTOM Hero, AWM Quantum Rail, Kyanos Supercar, or Jackpot Diamonds!", color = ArenaMuted, style = MaterialTheme.typography.bodyLarge)
            if (luckResult != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ArenaEmerald.copy(alpha = 0.2f))
                        .border(1.dp, ArenaEmerald, RoundedCornerShape(10.dp))
                        .clickable { onClearResult() }
                        .padding(12.dp)
                ) {
                    Text(luckResult, color = ArenaEmerald, style = MaterialTheme.typography.titleMedium)
                }
            }
            GoldEsportsButton(
                text = strings.spinOnce,
                onClick = onSpin,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                icon = Icons.Filled.Casino,
                testTag = "luck_spin_button"
            )
        }
    }
}

@Composable
private fun MissionsTab(
    profile: PersistedPlayerProfile,
    isAr: Boolean,
    strings: LocalizedStrings,
    onClaim: (MissionItem) -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(GameCatalogs.defaultMissions) { m ->
            val claimed = m.id in profile.claimedMissionIds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceElevated)
                    .border(1.dp, ArenaCardBorder, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (isAr) m.titleAr else m.titleEn, color = ArenaWhite, style = MaterialTheme.typography.titleMedium)
                    Text("+${m.rewardGold} ${strings.gold}  •  +${m.rewardDiamonds} ${strings.diamonds}", color = ArenaGoldBright, fontSize = 12.sp)
                }
                GoldEsportsButton(
                    text = if (claimed) strings.claimed else strings.claim,
                    enabled = !claimed,
                    onClick = { onClaim(m) },
                    modifier = Modifier.height(42.dp)
                )
            }
        }
    }
}

@Composable
private fun EventsTab(isAr: Boolean, strings: LocalizedStrings) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Image(
            painter = painterResource(id = R.drawable.img_event_banner),
            contentDescription = strings.events,
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (isAr) "موسم جزيرة التنين" else "SEASON 1: DRAGON ISLAND", color = ArenaGoldBright, style = MaterialTheme.typography.headlineMedium)
            Text(
                text = if (isAr) "خادم المبتدئين مفتوح الآن! العب في 4 جزر ثلاثية الأبعاد، افتح 10 أبطال، وقد 4 مركبات خارقة."
                else "Beginner Server Active! Drop across 4 3D islands, master all 10 heroes, enter multi-room houses, and drive 4 hypercars.",
                color = ArenaWhite,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun MailTab(isAr: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ArenaSurfaceElevated)
                .border(1.dp, ArenaGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(if (isAr) "مرحباً بك في ZIZWAR ARENA!" else "Welcome to ZIZWAR ARENA!", color = ArenaGoldBright, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (isAr) "تم تعيينك في خادم المبتدئين. تفقد مكافآت الـ 7 أيام في القائمة الجانبية."
                    else "You have been assigned to the Beginner Server. Check the 7D Rewards gift button in the lobby!",
                    color = ArenaMuted
                )
            }
        }
    }
}
