package com.example

import com.example.data.repository.GameRepository
import com.example.engine.BaronEvolutionForm
import com.example.engine.ChampionLevelUpEngine
import com.example.engine.CombatEngine
import com.example.engine.CombatPhase
import com.example.engine.CombatResolutionEngine
import com.example.engine.CombatState
import com.example.engine.EnemyAIController
import com.example.engine.PriorityHolder
import com.example.engine.RoundEngine
import com.example.engine.SpellResolver
import com.example.model.AdventureCatalog
import com.example.model.CardCatalog
import com.example.model.CardEffectType
import com.example.model.CardType
import com.example.model.ChampionLoadout
import com.example.model.Keyword
import com.example.model.Rarity
import com.example.model.Region
import com.example.model.RunState
import com.example.model.SpellSpeed
import com.example.model.UnitOnBoard
import com.example.model.isTitanic
import com.example.ui.components.CardInspectionHelper
import com.example.ui.components.baronEvolutionPortraitRes
import com.example.ui.components.cardPortraitRes
import com.example.ui.components.championPortraitRes
import com.example.ui.components.isFullFrameCardArt
import com.example.ui.components.keywordIconRes
import com.example.ui.components.unitPortraitRes
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.maxChampionForTesting
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class BaronNashorChampUnitTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun baseState(
        playerBoard: List<UnitOnBoard> = emptyList(),
        enemyBoard: List<UnitOnBoard> = emptyList(),
        round: Int = 1
    ): CombatState {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        return CombatState(
            encounterNode = node,
            adventure = adv,
            championId = "champ_baron_nashor",
            starLevel = 0,
            equippedRelics = emptyList(),
            activePowers = emptyList(),
            mutators = emptyList(),
            playerNexusHp = 50,
            playerMaxHp = 50,
            enemyNexusHp = 30,
            enemyMaxHp = 30,
            playerMana = 10,
            playerMaxMana = 10,
            playerSpellMana = 3,
            playerHasAttackToken = true,
            playerBoard = playerBoard,
            enemyBoard = enemyBoard,
            phase = CombatPhase.MAIN_ACTION_PHASE,
            priorityHolder = PriorityHolder.PLAYER,
            round = round
        )
    }

    @Test
    fun `champ_baron_nashor has empty deck star powers 1 to 6 and Lv2 config`() {
        val champ = CardCatalog.findChampionOrNull("champ_baron_nashor")
        assertNotNull(champ)
        champ!!

        assertEquals("Baron Nashor", champ.name)
        assertEquals(Region.RUNETERRA, champ.region)
        assertEquals("card_champ_baron_nashor", champ.cardId)
        assertEquals(0, champ.unlockFragmentCost)
        assertEquals(9, champ.baseDeck.size)
        assertEquals(18, champ.baseDeck.sumOf { it.copies })
        assertTrue(champ.baseDeck.all { it.copies == 2 })
        assertEquals(
            listOf(
                "card_au_trung_hu_khong",
                "card_bo_gai_hu_khong",
                "card_xuc_tu_lanh_tho",
                "card_ky_sinh",
                "card_an_mon",
                "card_be_cong_khong_gian",
                "card_su_gia_khe_nut",
                "card_noi_kinh_hoang_an_minh",
                "card_champ_baron_nashor"
            ),
            champ.baseDeck.map { it.cardId }
        )
        assertEquals(listOf(1, 2, 3, 4, 5, 6), champ.starPowers.map { it.starLevel })
        assertEquals("Bầy Sâu Hư Không", champ.starPowers[0].title)
        assertEquals("Ký Sinh Hư Không", champ.starPowers[1].title)
        assertEquals("Tế Đàn Hư Không", champ.starPowers[2].title)
        assertEquals("Mưa Gai & Axit Ăn Mòn", champ.starPowers[3].title)
        assertEquals("Nguồn Năng Lượng Hư Không", champ.starPowers[4].title)
        assertEquals("Chúa Tể Hư Không Tiến Hóa", champ.starPowers[5].title)
        assertTrue(champ.constellationNodes.isEmpty())
        assertEquals(champ.baseDeck, CardCatalog.applyLevelDeckItems("champ_baron_nashor", champ.baseDeck, 30))

        val baronCard = CardCatalog.findCardOrNull("card_champ_baron_nashor")
        assertNotNull(baronCard)
        baronCard!!
        assertEquals(CardType.CHAMPION, baronCard.type)
        assertTrue(baronCard.isChampion)
        assertEquals(9, baronCard.cost)
        assertEquals(2, baronCard.basePower)
        assertEquals(200, baronCard.baseHealth)
        assertEquals(1, baronCard.levelUpPowerBonus)
        assertEquals(20, baronCard.levelUpHealthBonus)
        assertEquals("Ta đã sống sót qua 2 vòng.", baronCard.levelUpRequirementText)
        assertEquals(Rarity.LEGENDARY, baronCard.rarity)
        assertFalse(baronCard.isCollectibleReward)
        assertTrue(baronCard.isTitanic())
        assertEquals("card_champ_baron_nashor", CardCatalog.championCardIdFor("champ_baron_nashor"))

        assertNotNull(championPortraitRes("champ_baron_nashor"))
        assertNotNull(cardPortraitRes("card_champ_baron_nashor"))
        assertTrue(isFullFrameCardArt("card_champ_baron_nashor"))
        val spellId = CardCatalog.championSpellIdFor("card_champ_baron_nashor")
        assertEquals("card_baron_phuc_han", spellId)
        assertNotNull(cardPortraitRes("card_baron_phuc_han"))
        assertTrue(isFullFrameCardArt("card_baron_phuc_han"))

        // Void keyword and token/landmark/spell cards have distinct drawable resources
        assertEquals("Hư Không", Keyword.VOID.displayName)
        assertTrue(Keyword.VOID.isSharablePositive)
        val allIconIds = Keyword.entries.map { keywordIconRes(it) }
        assertEquals(Keyword.entries.size, allIconIds.toSet().size)

        val grubCard = CardCatalog.findCardOrNull("card_au_trung_hu_khong")
        assertNotNull(grubCard)
        assertFalse(grubCard!!.isCollectibleReward)
        assertTrue(Keyword.VOID in grubCard.keywords)
        assertNotNull(cardPortraitRes("card_au_trung_hu_khong"))
        assertTrue(isFullFrameCardArt("card_au_trung_hu_khong"))

        val altarCard = CardCatalog.findCardOrNull("card_te_dan_hu_khong")
        assertNotNull(altarCard)
        assertEquals(CardType.LANDMARK, altarCard!!.type)
        assertEquals(1, altarCard.cost)
        assertEquals(Region.RUNETERRA, altarCard.region)
        assertEquals(Rarity.EPIC, altarCard.rarity)
        assertEquals(2, altarCard.countdownRounds)
        assertFalse(altarCard.isCollectibleReward)
        assertEquals(R.drawable.img_bn_te_dan_hu_khong, cardPortraitRes("card_te_dan_hu_khong"))
        assertTrue(isFullFrameCardArt("card_te_dan_hu_khong"))

        val axitCard = CardCatalog.findCardOrNull("card_axit")
        assertNotNull(axitCard)
        assertEquals(CardType.SPELL, axitCard!!.type)
        assertEquals(0, axitCard.cost)
        assertEquals(Region.BANDLE_CITY, axitCard.region)
        assertEquals(Rarity.COMMON, axitCard.rarity)
        assertEquals(com.example.model.SpellSpeed.FAST, axitCard.spellSpeed)
        assertFalse(axitCard.isCollectibleReward)
        assertEquals(R.drawable.img_bn_axit, cardPortraitRes("card_axit"))
        assertTrue(isFullFrameCardArt("card_axit"))

        val predatorSkill = CardCatalog.findCardOrNull("skill_baron_san_moi")
        assertNotNull(predatorSkill)
        assertEquals(com.example.model.SpellSpeed.SKILL, predatorSkill!!.spellSpeed)
        assertEquals(2, predatorSkill.effectValue)
        assertEquals(R.drawable.img_baron_san_moi, cardPortraitRes("skill_baron_san_moi"))
        assertTrue(isFullFrameCardArt("skill_baron_san_moi"))
    }

    @Test
    fun `champ_baron_nashor seeds unlocked at 1 star and maxes to 6 stars on max test button`() = runTest(testDispatcher) {
        val dao = FakeGameDao()
        val repo = GameRepository(dao, testDispatcher)
        repo.ensureSeeded()

        val seeded = repo.championLoadouts.first()["champ_baron_nashor"]
        assertNotNull(seeded)
        assertTrue(seeded!!.isUnlocked)
        assertEquals(1, seeded.starLevel)
        assertEquals(4, seeded.championLevel)
        assertEquals(3, seeded.unlockedRelicSlots)

        val vm = GameViewModel(repo)
        advanceUntilIdle()
        vm.maxChampionForTesting("champ_baron_nashor")
        advanceUntilIdle()

        val maxed = vm.uiState.value.championLoadouts["champ_baron_nashor"]!!
        assertEquals(30, maxed.championLevel)
        assertEquals(6, maxed.starLevel)
        assertEquals(3, maxed.unlockedRelicSlots)
    }

    @Test
    fun `void keyword grants +3+1 at 3 positive traits and +1+1 per other void ally dynamically`() {
        val logs = mutableListOf<String>()
        val cithria = CardCatalog.getCard("card_cithria")
        val voidOne = UnitOnBoard(
            instanceId = "v1",
            template = cithria,
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.VOID)
        )
        // Only 1 positive trait (VOID) -> no bonus
        var s = RoundEngine.refreshEvolveAndSeenKeywords(baseState(playerBoard = listOf(voidOne)), logs)
        assertEquals(2, s.playerBoard.single().power)
        assertEquals(2, s.playerBoard.single().health)
        assertEquals(0, s.playerBoard.single().voidAuraPowerBonus)

        // Add ally with 2 more traits (OVERWHELM + BARRIER) -> total 3 traits -> +3|+1
        val bufferAlly = UnitOnBoard(
            instanceId = "ally_traits",
            template = cithria,
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.OVERWHELM),
            hasBarrier = true
        )
        s = RoundEngine.refreshEvolveAndSeenKeywords(
            s.copy(playerBoard = listOf(s.playerBoard.single(), bufferAlly)),
            logs
        )
        val boostedVoidOne = s.playerBoard.first { it.instanceId == "v1" }
        assertEquals(5, boostedVoidOne.power)
        assertEquals(3, boostedVoidOne.health)
        assertEquals(3, boostedVoidOne.voidAuraPowerBonus)
        assertEquals(1, boostedVoidOne.voidAuraHealthBonus)

        // Add second Void ally -> both Void allies get +4|+2
        val voidTwo = UnitOnBoard(
            instanceId = "v2",
            template = cithria,
            ownerIsPlayer = true,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.VOID)
        )
        s = RoundEngine.refreshEvolveAndSeenKeywords(
            s.copy(playerBoard = s.playerBoard + voidTwo),
            logs
        )
        val v1WithFriend = s.playerBoard.first { it.instanceId == "v1" }
        val v2WithFriend = s.playerBoard.first { it.instanceId == "v2" }
        assertEquals(6, v1WithFriend.power)
        assertEquals(4, v1WithFriend.health)
        assertEquals(7, v2WithFriend.power)
        assertEquals(6, v2WithFriend.health)

        // Pop barrier on ally_traits -> drops from 3 traits to 2 traits -> Void aura turns off
        s = CombatResolutionEngine.damageUnit(s, "ally_traits", isEnemy = false, damage = 1, isSpell = false, logs = logs)
        val v1NoBarrier = s.playerBoard.first { it.instanceId == "v1" }
        val v2NoBarrier = s.playerBoard.first { it.instanceId == "v2" }
        assertEquals(2, v1NoBarrier.power)
        assertEquals(2, v1NoBarrier.health)
        assertEquals(3, v2NoBarrier.power)
        assertEquals(4, v2NoBarrier.health)
    }

    @Test
    fun `champ_baron_nashor levels up after surviving 2 rounds keeps immunities and replaces round end`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val champ = CardCatalog.getChampion("champ_baron_nashor")
        val run = RunState(
            runId = "run_baron_test",
            adventureId = adv.id,
            championId = "champ_baron_nashor",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = champ.baseDeck
        )
        val loadout = ChampionLoadout(championId = "champ_baron_nashor", isUnlocked = true, starLevel = 0, championLevel = 1)
        val combat = CombatEngine.createEncounter(run, loadout, adv, node, rngSeed = 7L)
        assertEquals(6, combat.playerHand.size)
        assertTrue(combat.playerHand.any { it.template.id == "card_champ_baron_nashor" })

        val logs = mutableListOf<String>()
        val baronTmpl = CardCatalog.getCard("card_champ_baron_nashor")
        val playerBaron = UnitOnBoard(
            instanceId = "p_champ_baron",
            template = baronTmpl,
            ownerIsPlayer = true,
            power = 2,
            health = 200,
            maxHealth = 200,
            keywords = emptySet()
        )
        val enemyWeak = UnitOnBoard(
            instanceId = "e_weak",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 5,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val secondBaronInHand = RoundEngine.createHandInstance(baronTmpl)
        var s = baseState(
            playerBoard = listOf(playerBaron),
            enemyBoard = listOf(enemyWeak),
            round = 1
        ).copy(playerHand = listOf(secondBaronInHand))

        // Sync champion spell in hand
        s = RoundEngine.syncChampionSpellsInHand(s)
        assertEquals("card_baron_phuc_han", s.playerHand.single().template.id)

        // Cannot auto-level before surviving 2 rounds
        s = ChampionLevelUpEngine.checkChampionLevelUps(s, logs, isRoundStart = true)
        assertFalse(s.playerBoard.single().isLeveledUp)

        // Immunities: silence, recall, obliterate, non-damage remove, transform
        s = CombatResolutionEngine.silenceUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.recallUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.obliterateUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.removeUnit(s, "p_champ_baron", isEnemy = false, logs = logs)
        s = CombatEngine.transformPlayerUnitToTemplate(s, "p_champ_baron", CardCatalog.getCard("card_cithria"), logs)
        val intactBaron = s.playerBoard.single()
        assertEquals("card_champ_baron_nashor", intactBaron.template.id)
        assertFalse(intactBaron.isSilenced)

        // End of Round 1: enemy (5|2) strikes Baron -> Baron 195 HP; Baron kills enemy & gains +2|+0 -> 4|195, progress 1/2 (still Lv1)
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        assertTrue(s.enemyBoard.isEmpty())
        val afterR1 = s.playerBoard.single()
        assertFalse(afterR1.isLeveledUp)
        assertEquals(1, afterR1.levelProgress)
        assertEquals(1, afterR1.baronRoundsPresent)
        assertEquals(4, afterR1.power)
        assertEquals(195, afterR1.health)

        // End of Round 2: Lv1 Round End +2|+0 (6|195), then Level up at 2/2 survived (+1|+20 -> 7|215, max 220), +3|+1 Void aura -> 10|216 (max 221), then R3 Start +2|+0 -> 12|216
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        val afterR2 = s.playerBoard.single()
        assertTrue(afterR2.isLeveledUp)
        assertTrue(Keyword.VOID in afterR2.keywords)
        assertTrue(Keyword.FEARSOME in afterR2.keywords)
        assertTrue(Keyword.BRASH in afterR2.keywords)
        assertEquals(12, afterR2.power)
        assertEquals(216, afterR2.health)
        assertEquals(221, afterR2.maxHealth)
        assertEquals(3, afterR2.voidAuraPowerBonus)
        assertEquals(1, afterR2.voidAuraHealthBonus)

        // Lv2 keeps immunities
        s = CombatResolutionEngine.silenceUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.recallUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.obliterateUnit(s, "p_champ_baron", isEnemy = false, isSpell = true, logs = logs)
        s = CombatResolutionEngine.removeUnit(s, "p_champ_baron", isEnemy = false, logs = logs)
        assertEquals(1, s.playerBoard.size)
        assertFalse(s.playerBoard.single().isSilenced)

        // Lv2 does NOT trigger Lv1 Round End enemy-strike-exchange
        val enemyObserver = UnitOnBoard(
            instanceId = "e_obs",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 4,
            health = 5,
            maxHealth = 5,
            keywords = emptySet()
        )
        s = RoundEngine.advanceToNextRound(s.copy(enemyBoard = listOf(enemyObserver)), logs, Random(1))
        assertTrue(s.enemyBoard.any { it.instanceId == "e_obs" && it.health == 5 })
        // Round 4 Start gave +3|+0 (cap), health stayed 216
        val afterR3 = s.playerBoard.single()
        assertEquals(15, afterR3.power)
        assertEquals(216, afterR3.health)

        // Casting card_baron_phuc_han shuffles a Baron Nashor champion copy into playerDrawPile
        val deckBefore = s.playerDrawPile.size
        s = CombatEngine.resolveSingleSpellEffect(
            state = s,
            card = CardCatalog.getCard("card_baron_phuc_han"),
            sourceIsPlayer = true,
            targetUnitId = "e_obs",
            logs = logs,
            rng = Random(1)
        )
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_obs" })
        assertEquals(deckBefore + 1, s.playerDrawPile.size)
        assertTrue(s.playerDrawPile.any { it.template.id == "card_champ_baron_nashor" })
    }

    @Test
    fun `baron lv2 aura grants +2+1 and tough to other allies and cleans up when baron leaves`() {
        val logs = mutableListOf<String>()
        val baronTmpl = CardCatalog.getCard("card_champ_baron_nashor")
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val toughPoroTmpl = CardCatalog.getCard("card_tough_poro")

        val lv1Baron = UnitOnBoard(
            instanceId = "p_baron",
            template = baronTmpl,
            ownerIsPlayer = true,
            power = 2,
            health = 200,
            maxHealth = 200,
            keywords = emptySet()
        )
        val bear = UnitOnBoard(
            instanceId = "p_bear",
            template = bearTmpl,
            ownerIsPlayer = true,
            power = 4,
            health = 6,
            maxHealth = 6,
            keywords = emptySet()
        )
        val toughPoro = UnitOnBoard(
            instanceId = "p_poro",
            template = toughPoroTmpl,
            ownerIsPlayer = true,
            power = 1,
            health = 1,
            maxHealth = 1,
            keywords = setOf(Keyword.TOUGH)
        )

        var s = baseState(playerBoard = listOf(lv1Baron, bear, toughPoro))
        // Level up Baron Lv1 -> Lv2 directly
        s = ChampionLevelUpEngine.levelUpSpecificChampion(s, "p_baron", logs)

        val baronLv2 = s.playerBoard.first { it.instanceId == "p_baron" }
        assertTrue(baronLv2.isLeveledUp)
        // Base 3|220 + Void (+3|+1) = 6|221 (Baron itself does NOT receive Baron Buff)
        assertEquals(6, baronLv2.power)
        assertEquals(221, baronLv2.health)
        assertEquals(0, baronLv2.baronBuffPowerBonus)
        assertFalse(Keyword.TOUGH in baronLv2.keywords)

        val buffedBear = s.playerBoard.first { it.instanceId == "p_bear" }
        assertEquals(6, buffedBear.power)
        assertEquals(7, buffedBear.health)
        assertEquals(2, buffedBear.baronBuffPowerBonus)
        assertEquals(1, buffedBear.baronBuffHealthBonus)
        assertTrue(Keyword.TOUGH in buffedBear.keywords)

        val buffedPoro = s.playerBoard.first { it.instanceId == "p_poro" }
        assertEquals(3, buffedPoro.power)
        assertEquals(2, buffedPoro.health)
        assertTrue(Keyword.TOUGH in buffedPoro.keywords)
        assertFalse(buffedPoro.baronBuffGrantedTough)

        // Newly summoned ally while Baron Lv2 is on board also receives Baron Buff
        val (afterSummon, newAllyId) = SpellResolver.summonPlayerUnit(
            s,
            RoundEngine.createHandInstance(bearTmpl),
            logs,
            rng = Random(1)
        )
        s = afterSummon
        val summonedAlly = s.playerBoard.first { it.instanceId == newAllyId }
        assertEquals(6, summonedAlly.power)
        assertEquals(7, summonedAlly.health)
        assertTrue(Keyword.TOUGH in summonedAlly.keywords)

        // Lethal damage kills Baron Lv2 -> Bear loses +2|+1 and TOUGH; Tough Poro loses +2|+1 but keeps innate TOUGH
        s = CombatResolutionEngine.damageUnit(s, "p_baron", isEnemy = false, damage = 500, isSpell = false, logs = logs)
        assertNull(s.playerBoard.firstOrNull { it.instanceId == "p_baron" })

        val bearAfterBaronDeath = s.playerBoard.first { it.instanceId == "p_bear" }
        assertEquals(4, bearAfterBaronDeath.power)
        assertEquals(6, bearAfterBaronDeath.health)
        assertFalse(Keyword.TOUGH in bearAfterBaronDeath.keywords)

        val poroAfterBaronDeath = s.playerBoard.first { it.instanceId == "p_poro" }
        assertEquals(1, poroAfterBaronDeath.power)
        assertEquals(1, poroAfterBaronDeath.health)
        assertTrue(Keyword.TOUGH in poroAfterBaronDeath.keywords)
    }

    @Test
    fun `baron lv2 round start grants +1 then +2 then +3 capped power and enemy boss stays unleveled`() {
        val logs = mutableListOf<String>()
        val baronTmpl = CardCatalog.getCard("card_champ_baron_nashor")
        val bossTmpl = CardCatalog.getCard("card_baron_nashor")

        // Summon Lv2 Baron directly with 0 rounds present
        var s = baseState(
            enemyBoard = listOf(
                UnitOnBoard(
                    instanceId = "e_boss_baron",
                    template = bossTmpl,
                    ownerIsPlayer = false,
                    power = 2,
                    health = 200,
                    maxHealth = 200,
                    keywords = emptySet()
                )
            )
        ).copy(leveledUpPlayerChampionIds = setOf("card_champ_baron_nashor"))

        val (afterSummon, baronId) = SpellResolver.summonPlayerUnit(
            s,
            RoundEngine.createHandInstance(baronTmpl),
            logs,
            rng = Random(1)
        )
        s = afterSummon
        val initialBaron = s.playerBoard.first { it.instanceId == baronId!! }
        assertTrue(initialBaron.isLeveledUp)
        // Base 3|220 + Void (+3|+1) = 6|221
        assertEquals(6, initialBaron.power)
        assertEquals(221, initialBaron.health)
        assertEquals(0, initialBaron.baronRoundsPresent)

        // Round 2 Start: +1|+0 -> 7|221
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        assertEquals(7, s.playerBoard.first { it.instanceId == baronId }.power)
        assertEquals(1, s.playerBoard.first { it.instanceId == baronId }.baronRoundsPresent)

        // Round 3 Start: +2|+0 -> 9|221
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        assertEquals(9, s.playerBoard.first { it.instanceId == baronId }.power)
        assertEquals(2, s.playerBoard.first { it.instanceId == baronId }.baronRoundsPresent)

        // Round 4 Start: +3|+0 (cap) -> 12|221
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        assertEquals(12, s.playerBoard.first { it.instanceId == baronId }.power)
        assertEquals(3, s.playerBoard.first { it.instanceId == baronId }.baronRoundsPresent)

        // Round 5 Start: +3|+0 (still capped at +3|+0) -> 15|221
        s = RoundEngine.advanceToNextRound(s, logs, Random(1))
        assertEquals(15, s.playerBoard.first { it.instanceId == baronId }.power)

        // Enemy boss Baron never levels up
        val bossUnit = s.enemyBoard.first { it.instanceId == "e_boss_baron" }
        assertFalse(bossUnit.isLeveledUp)
        assertFalse(ChampionLevelUpEngine.upgradeChampionUnitToLv2(bossUnit).isLeveledUp)
    }

    @Test
    fun `baron 1 star summons void grub on round start only in first 2 rounds`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val champ = CardCatalog.getChampion("champ_baron_nashor")
        val run = RunState(
            runId = "run_baron_1star",
            adventureId = adv.id,
            championId = "champ_baron_nashor",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = champ.baseDeck
        )
        val loadout = ChampionLoadout(championId = "champ_baron_nashor", isUnlocked = true, starLevel = 1, championLevel = 1)
        val logs = mutableListOf<String>()

        // Round 1 Start (Game Start): 1 Void Grub summoned
        var s = CombatEngine.createEncounter(run, loadout, adv, node, rngSeed = 11L)
        assertEquals(1, s.round)
        assertEquals(1, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })
        val grub1 = s.playerBoard.single { it.template.id == "card_au_trung_hu_khong" }
        assertEquals(1, grub1.power)
        assertEquals(2, grub1.health)
        assertTrue(Keyword.VOID in grub1.keywords)

        // Round 2 Start: 2nd Void Grub summoned
        s = RoundEngine.advanceToNextRound(s, logs, Random(11L))
        assertEquals(2, s.round)
        assertEquals(2, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })

        // Round 3 Start: no more Void Grub summoned
        s = RoundEngine.advanceToNextRound(s, logs, Random(11L))
        assertEquals(3, s.round)
        assertEquals(2, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })
    }

    @Test
    fun `baron 2 star marks enemies damaged by void units or skills and summons void grub on death`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val champ = CardCatalog.getChampion("champ_baron_nashor")
        val run = RunState(
            runId = "run_baron_2star",
            adventureId = adv.id,
            championId = "champ_baron_nashor",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = champ.baseDeck
        )
        val loadout2Star = ChampionLoadout(championId = "champ_baron_nashor", isUnlocked = true, starLevel = 2, championLevel = 1)
        val encounter = CombatEngine.createEncounter(run, loadout2Star, adv, node, rngSeed = 12L)
        // Standard 2★ +1 starting mana gem + 1 Void Grub at Round 1 Start
        assertTrue(encounter.playerMaxMana >= 2)
        assertEquals(1, encounter.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })

        val logs = mutableListOf<String>()
        val grubTmpl = CardCatalog.getCard("card_au_trung_hu_khong")
        val cithriaTmpl = CardCatalog.getCard("card_cithria")
        val bearTmpl = CardCatalog.getCard("card_badgerbear")

        val voidStriker = UnitOnBoard(
            instanceId = "p_void",
            template = grubTmpl,
            ownerIsPlayer = true,
            power = 2,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.VOID)
        )
        val nonVoidAlly = UnitOnBoard(
            instanceId = "p_non_void",
            template = cithriaTmpl,
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val recluseWithVoid = UnitOnBoard(
            instanceId = "p_recluse_void",
            template = CardCatalog.getCard("card_skittering_recluse"),
            ownerIsPlayer = true,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = setOf(Keyword.VOID)
        )
        val enemySurvive = UnitOnBoard(
            instanceId = "e_survive",
            template = bearTmpl,
            ownerIsPlayer = false,
            power = 1,
            health = 6,
            maxHealth = 6,
            keywords = emptySet()
        )
        val enemyOneShot = UnitOnBoard(
            instanceId = "e_oneshot",
            template = cithriaTmpl,
            ownerIsPlayer = false,
            power = 1,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val enemyBarrier = UnitOnBoard(
            instanceId = "e_barrier",
            template = bearTmpl,
            ownerIsPlayer = false,
            power = 1,
            health = 5,
            maxHealth = 5,
            keywords = setOf(Keyword.BARRIER),
            hasBarrier = true
        )
        val enemyNonVoidTarget = UnitOnBoard(
            instanceId = "e_nonvoid",
            template = bearTmpl,
            ownerIsPlayer = false,
            power = 1,
            health = 7,
            maxHealth = 7,
            keywords = emptySet()
        )
        val enemyDeathless = UnitOnBoard(
            instanceId = "e_deathless",
            template = cithriaTmpl,
            ownerIsPlayer = false,
            power = 5,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.DEATHLESS),
            hasDeathless = true
        )

        var s = baseState(
            playerBoard = listOf(voidStriker, nonVoidAlly, recluseWithVoid),
            enemyBoard = listOf(enemySurvive, enemyOneShot, enemyBarrier, enemyNonVoidTarget, enemyDeathless)
        ).copy(starLevel = 2)

        // 1. Non-Void strike does NOT mark enemy
        s = CombatResolutionEngine.performNonCombatStrike(
            state = s,
            strikerId = "p_non_void",
            strikerIsPlayer = true,
            targetId = "e_nonvoid",
            targetIsEnemy = true,
            logs = logs,
            rng = Random(1)
        )
        assertFalse(s.enemyBoard.first { it.instanceId == "e_nonvoid" }.hasParasiteMark)

        // 2. Barrier absorbs Void strike -> 0 real damage -> NOT marked
        s = CombatResolutionEngine.performNonCombatStrike(
            state = s,
            strikerId = "p_void",
            strikerIsPlayer = true,
            targetId = "e_barrier",
            targetIsEnemy = true,
            logs = logs,
            rng = Random(1)
        )
        assertFalse(s.enemyBoard.first { it.instanceId == "e_barrier" }.hasParasiteMark)

        // 3. Void non-combat strike deals real damage -> marks e_survive
        s = CombatResolutionEngine.performNonCombatStrike(
            state = s,
            strikerId = "p_void",
            strikerIsPlayer = true,
            targetId = "e_survive",
            targetIsEnemy = true,
            logs = logs,
            rng = Random(1)
        )
        val markedEnemy = s.enemyBoard.first { it.instanceId == "e_survive" }
        assertTrue(markedEnemy.hasParasiteMark)
        val inspectMarked = CardInspectionHelper.fromBoardUnit(markedEnemy, s)
        assertTrue(inspectMarked.modifiers.any { it.title == "Ấn Ký Sinh" && it.testTag == "unit_inspect_parasite_mark" })

        // Silencing a marked enemy clears Ấn Ký Sinh
        s = CombatResolutionEngine.silenceUnit(s, "e_nonvoid", isEnemy = true, isSpell = true, logs = logs)
        assertFalse(s.enemyBoard.first { it.instanceId == "e_nonvoid" }.hasParasiteMark)

        // When marked e_survive later dies from non-Void source, summon 1 Void Grub
        val grubCountBefore = s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" }
        s = CombatResolutionEngine.damageUnit(s, "e_survive", isEnemy = true, damage = 10, isSpell = true, logs = logs)
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_survive" })
        assertEquals(grubCountBefore + 1, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })

        // 4. Void unit one-shot lethal strike immediately triggers Ký Sinh Hư Không summon on death
        val grubCountBeforeOneShot = s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" }
        s = CombatResolutionEngine.performNonCombatStrike(
            state = s,
            strikerId = "p_void",
            strikerIsPlayer = true,
            targetId = "e_oneshot",
            targetIsEnemy = true,
            logs = logs,
            rng = Random(1)
        )
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_oneshot" })
        assertEquals(grubCountBeforeOneShot + 1, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })

        // 5. Skill from Void unit (sourceHasVoid = true) marks surviving enemies (including e_deathless & e_barrier without barrier now)
        val grubCountBeforeSkill = s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" }
        s = CombatEngine.queueSkillToStack(
            state = s,
            skillCard = CardCatalog.getCard("skill_skittering_recluse"),
            sourceIsPlayer = true,
            logs = logs,
            sourceHasVoid = true
        )
        s = CombatEngine.resolveSpellStack(s, rng = Random(1))
        assertTrue(s.enemyBoard.first { it.instanceId == "e_deathless" }.hasParasiteMark)
        assertTrue(s.enemyBoard.first { it.instanceId == "e_nonvoid" }.hasParasiteMark)
        assertEquals(grubCountBeforeSkill, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })

        // 6. Deathless marked enemy dies -> summons 1 Void Grub and revives WITHOUT hasParasiteMark
        s = CombatResolutionEngine.damageUnit(s, "e_deathless", isEnemy = true, damage = 5, isSpell = false, logs = logs)
        assertEquals(grubCountBeforeSkill + 1, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })
        val revivedDeathless = s.enemyBoard.single { it.template.id == "card_cithria" }
        assertFalse(revivedDeathless.hasParasiteMark)
    }

    @Test
    fun `baron 3 star summons void altar granting +2+2 aura and reducing baron cost by 2 everywhere on countdown`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val champ = CardCatalog.getChampion("champ_baron_nashor")
        val run = RunState(
            runId = "run_baron_3star",
            adventureId = adv.id,
            championId = "champ_baron_nashor",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = champ.baseDeck
        )
        val loadout3Star = ChampionLoadout(championId = "champ_baron_nashor", isUnlocked = true, starLevel = 3, championLevel = 1)
        val logs = mutableListOf<String>()

        var s = CombatEngine.createEncounter(run, loadout3Star, adv, node, rngSeed = 13L)
        assertEquals(1, s.round)

        // Game Start: Tế Đàn Hư Không (Countdown 2) + 1 Ấu Trùng Hư Không
        val altar = s.playerBoard.firstOrNull { it.template.id == "card_te_dan_hu_khong" }
        assertNotNull(altar)
        assertEquals(CardType.LANDMARK, altar!!.template.type)
        assertEquals(2, altar.countdownRemaining)
        assertEquals(0, altar.voidAltarAuraPowerBonus)

        val grubR1 = s.playerBoard.single { it.template.id == "card_au_trung_hu_khong" }
        // Base 1|2 + Tế Đàn Hư Không (+2|+2) = 3|4
        assertEquals(3, grubR1.power)
        assertEquals(4, grubR1.health)
        assertEquals(4, grubR1.maxHealth)
        assertEquals(2, grubR1.voidAltarAuraPowerBonus)
        assertEquals(2, grubR1.voidAltarAuraHealthBonus)

        val inspectGrub = CardInspectionHelper.fromBoardUnit(grubR1, s)
        assertTrue(inspectGrub.modifiers.any { it.title == "Tế Đàn Hư Không" && it.detail == "+2|+2" && it.testTag == "unit_inspect_void_altar_aura" })

        // Newly summoned ally while Altar is on board also gains +2|+2; Baron still costs 9 before Countdown finishes
        val champBaronHand = s.playerHand.first { it.template.id == "card_champ_baron_nashor" }
        val bossBaronHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_baron_nashor"), isCreated = true)
        s = s.copy(playerHand = s.playerHand + bossBaronHand)
        assertEquals(9, s.effectivePlayCost(champBaronHand))
        assertEquals(9, s.effectivePlayCost(bossBaronHand))

        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val (afterBear, bearId) = SpellResolver.summonPlayerUnit(s, RoundEngine.createHandInstance(bearTmpl), logs, rng = Random(13L))
        s = afterBear
        val summonedBear = s.playerBoard.first { it.instanceId == bearId }
        assertEquals(bearTmpl.basePower + 2, summonedBear.power)
        assertEquals(bearTmpl.baseHealth + 2, summonedBear.health)

        // Round 2 Start: Altar ticks Countdown 2 -> 1 (still on board, +2|+2 stays) & 2nd Void Grub summoned at 3|4
        s = RoundEngine.advanceToNextRound(s, logs, Random(13L))
        assertEquals(2, s.round)
        val altarR2 = s.playerBoard.firstOrNull { it.template.id == "card_te_dan_hu_khong" }
        assertNotNull(altarR2)
        assertEquals(1, altarR2!!.countdownRemaining)
        assertEquals(2, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })
        assertTrue(s.playerBoard.filter { it.template.id == "card_au_trung_hu_khong" }.all { it.power == 3 && it.health == 4 })
        assertEquals(9, s.effectivePlayCost(s.playerHand.first { it.template.id == "card_champ_baron_nashor" }))

        // Round 3 Start: Altar ticks Countdown 1 -> 0, vanishes, aura clears (+2|+2 removed), Baron costs -2 everywhere (9 -> 7), NO 3rd grub
        s = RoundEngine.advanceToNextRound(s, logs, Random(13L))
        assertEquals(3, s.round)
        assertNull(s.playerBoard.firstOrNull { it.template.id == "card_te_dan_hu_khong" })
        assertEquals(2, s.baronCostReductionEverywhere)
        assertEquals(2, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })

        s.playerBoard.filter { it.template.id == "card_au_trung_hu_khong" }.forEach { grub ->
            assertEquals(1, grub.power)
            assertEquals(2, grub.health)
            assertEquals(0, grub.voidAltarAuraPowerBonus)
            assertEquals(0, grub.voidAltarAuraHealthBonus)
        }
        val bearAfterAltar = s.playerBoard.first { it.instanceId == bearId }
        assertEquals(bearTmpl.basePower, bearAfterAltar.power)
        assertEquals(bearTmpl.baseHealth, bearAfterAltar.health)

        assertEquals(7, s.effectivePlayCost(s.playerHand.first { it.template.id == "card_champ_baron_nashor" }))
        assertEquals(7, s.effectivePlayCost(s.playerHand.first { it.template.id == "card_baron_nashor" }))
    }

    @Test
    fun `baron 4 star pings highest hp enemy per void ally and axit permanently reduces power each round`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val champ = CardCatalog.getChampion("champ_baron_nashor")
        val run = RunState(
            runId = "run_baron_4star",
            adventureId = adv.id,
            championId = "champ_baron_nashor",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = champ.baseDeck
        )
        val loadout4Star = ChampionLoadout(championId = "champ_baron_nashor", isUnlocked = true, starLevel = 4, championLevel = 1)
        val logs = mutableListOf<String>()

        // Round 1 Start: creates non-fleeting Axit in hand alongside 3★ Altar and 1★ Void Grub
        val initial = CombatEngine.createEncounter(run, loadout4Star, adv, node, rngSeed = 14L)
        val initialAxit = initial.playerHand.find { it.template.id == "card_axit" }
        assertNotNull(initialAxit)
        assertFalse(initialAxit!!.isFleeting)
        assertEquals(0, initial.effectivePlayCost(initialAxit))

        // Set up 3 Void allies + 2 enemies (e_tall 4|5, e_mid 3|3, plus e_shield with SpellShield 3|4)
        val grubTmpl = CardCatalog.getCard("card_au_trung_hu_khong")
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val cithriaTmpl = CardCatalog.getCard("card_cithria")
        val void1 = UnitOnBoard("v1", grubTmpl, true, 1, 1, 1, setOf(Keyword.VOID))
        val void2 = UnitOnBoard("v2", grubTmpl, true, 1, 1, 1, setOf(Keyword.VOID))
        val void3 = UnitOnBoard("v3", grubTmpl, true, 1, 1, 1, setOf(Keyword.VOID))
        val enemyTall = UnitOnBoard("e_tall", bearTmpl, false, 4, 5, 5, emptySet())
        val enemyMid = UnitOnBoard("e_mid", cithriaTmpl, false, 3, 3, 3, emptySet())
        val enemyShield = UnitOnBoard("e_shield", bearTmpl, false, 3, 4, 4, setOf(Keyword.SPELLSHIELD), hasSpellShield = true)

        var s = baseState(
            playerBoard = listOf(void1, void2, void3),
            enemyBoard = listOf(enemyTall, enemyMid, enemyShield),
            round = 3
        ).copy(starLevel = 4)

        // Apply Round Start hook at round 3 (no 1★/3★ grub summon): 3 Void allies -> 3 separate 1-dmg pings on highest HP:
        // Ping 1: e_tall (5 -> 4), Ping 2: e_tall (4 == e_shield 4, higher power 4 > 3 -> 3), Ping 3: e_shield (4 -> 3)
        s = RoundEngine.applyRoundStartHooks(s, isGameStart = false, rng = Random(14L))
        assertEquals(3, s.enemyBoard.first { it.instanceId == "e_tall" }.health)
        assertEquals(3, s.enemyBoard.first { it.instanceId == "e_shield" }.health)
        assertEquals(3, s.enemyBoard.first { it.instanceId == "e_mid" }.health)
        val axitInHand = s.playerHand.find { it.template.id == "card_axit" }
        assertNotNull(axitInHand)
        assertFalse(axitInHand!!.isFleeting)

        // Cast Axit on e_shield -> popped SpellShield, NO damage and NO acid infection
        s = CombatEngine.playCardFromHand(s, axitInHand.instanceId, targetUnitId = "e_shield", rng = Random(14L))
        s = CombatEngine.resolveSpellStack(s, rng = Random(14L))
        val afterShieldAxit = s.enemyBoard.first { it.instanceId == "e_shield" }
        assertFalse(afterShieldAxit.hasSpellShield)
        assertEquals(3, afterShieldAxit.health)
        assertFalse(afterShieldAxit.hasAcidInfection)

        // Cast another Axit on e_tall -> deals 1 spell damage (3 -> 2) and inflicts Nhiễm Axit
        val secondAxit = RoundEngine.createHandInstance(CardCatalog.getCard("card_axit"), isCreated = true)
        s = s.copy(playerHand = s.playerHand + secondAxit, priorityHolder = PriorityHolder.PLAYER)
        s = CombatEngine.playCardFromHand(s, secondAxit.instanceId, targetUnitId = "e_tall", rng = Random(14L))
        s = CombatEngine.resolveSpellStack(s, rng = Random(14L))
        val infectedTall = s.enemyBoard.first { it.instanceId == "e_tall" }
        assertEquals(2, infectedTall.health)
        assertTrue(infectedTall.hasAcidInfection)
        assertEquals(4, infectedTall.power)
        val inspectInfected = CardInspectionHelper.fromBoardUnit(infectedTall, s)
        assertTrue(inspectInfected.modifiers.any { it.title == "Nhiễm Axit" && it.testTag == "unit_inspect_acid_infection" })

        // Next Round Start: Nhiễm Axit permanently reduces e_tall's power 4 -> 3 (note: 4★ 3-ping also kills e_shield/e_mid down or hits e_tall depending on HP, so set e_mid HP high to isolate tick)
        s = s.copy(
            enemyBoard = s.enemyBoard.map {
                if (it.instanceId == "e_mid") it.copy(health = 20, maxHealth = 20) else it
            }
        )
        s = RoundEngine.advanceToNextRound(s, logs, Random(14L))
        val tallAfterR2 = s.enemyBoard.first { it.instanceId == "e_tall" }
        assertEquals(3, tallAfterR2.power)
        assertTrue(tallAfterR2.hasAcidInfection)
        assertFalse(s.playerHand.none { it.template.id == "card_axit" })

        // Advance another round: permanently reduces power 3 -> 2
        s = RoundEngine.advanceToNextRound(s, logs, Random(14L))
        val tallAfterR3 = s.enemyBoard.first { it.instanceId == "e_tall" }
        assertEquals(2, tallAfterR3.power)

        // Silencing infected enemy clears hasAcidInfection
        s = CombatResolutionEngine.silenceUnit(s, "e_tall", isEnemy = true, isSpell = true, logs = logs)
        assertFalse(s.enemyBoard.first { it.instanceId == "e_tall" }.hasAcidInfection)
    }

    @Test
    fun `baron 5 star grants +1 extra starting mana for total 3 starting mana`() {
        val adv = AdventureCatalog.getAdventure("adv_demacia_outskirts")
        val node = adv.mapNodes.first { it.id == "d_fight_1a" }
        val champ = CardCatalog.getChampion("champ_baron_nashor")
        val run = RunState(
            runId = "run_baron_5star",
            adventureId = adv.id,
            championId = "champ_baron_nashor",
            currentNodeId = node.id,
            completedNodeIds = emptyList(),
            currentNexusHp = 50,
            maxNexusHp = 50,
            gold = 100,
            rerollsRemaining = 2,
            revivesRemaining = 1,
            activePowerIds = emptyList(),
            runDeck = champ.baseDeck
        )
        val loadout5Star = ChampionLoadout(championId = "champ_baron_nashor", isUnlocked = true, starLevel = 5, championLevel = 1)
        val encounter = CombatEngine.createEncounter(run, loadout5Star, adv, node, rngSeed = 15L)
        assertEquals(3, encounter.playerMana)
        assertEquals(3, encounter.playerMaxMana)
        assertEquals(2, encounter.championMilestoneManaBonus)
    }

    @Test
    fun `baron 6 star Form 1 Predator deals rounded up half HP and skill AOE with skill bonuses and locks until chosen`() {
        val logs = mutableListOf<String>()
        val baronTmpl = CardCatalog.getCard("card_champ_baron_nashor")
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val spellSkillPower = com.example.model.PowerTemplate(
            id = "pow_test_skill_plus1",
            name = "Test Skill +1",
            description = "+1 skill damage",
            rarity = Rarity.RARE,
            spellSkillDamageBonus = 1
        )
        val baronAlmostLv2 = UnitOnBoard(
            instanceId = "p_baron",
            template = baronTmpl,
            ownerIsPlayer = true,
            power = 2,
            health = 200,
            maxHealth = 200,
            keywords = emptySet(),
            levelProgress = 1
        )
        // Enemy A: highest power 7|5 -> half of 5 rounded up = 3 (5->2), then 2+1=3 AOE skill -> dies!
        val enemyHighPow = UnitOnBoard("e_high_pow", bearTmpl, false, 7, 5, 5, emptySet())
        // Enemy B: lower power 3|10 -> takes 2+1=3 AOE skill -> 10 -> 7 HP (plus 4★ pings on Round Start: Lv2 Baron + 0 others = 1 ping -> 6 HP)
        val enemyTank = UnitOnBoard("e_tank", bearTmpl, false, 3, 10, 10, emptySet())

        var s = baseState(
            playerBoard = listOf(baronAlmostLv2),
            enemyBoard = listOf(enemyHighPow, enemyTank),
            round = 1
        ).copy(
            starLevel = 6,
            activePowers = listOf(spellSkillPower)
        )

        // Advance Round 1 -> Round 2 (Enemy gets Round 2 attack token -> roundInitiator = ENEMY)
        // Baron survives Round 1 -> progress 2/2 -> Lv2! pendingBaronEvolutionChoice must open & hold PLAYER priority
        s = RoundEngine.advanceToNextRound(s, logs, Random(16L))
        assertEquals(2, s.round)
        val pendingChoice = requireNotNull(s.pendingBaronEvolutionChoice)
        assertEquals(PriorityHolder.PLAYER, s.priorityHolder)
        assertEquals(PriorityHolder.ENEMY, pendingChoice.resumePriority)
        assertTrue(pendingChoice.triggerRoundStartOnSelect)

        // Guarded: cannot pass priority, play cards, or enter attack while evolution choice is pending
        assertEquals(s, CombatEngine.passPriority(s))
        val axitCard = s.playerHand.first { it.template.id == "card_axit" }
        assertFalse(CombatEngine.canPlayCard(s, axitCard))
        assertNotNull(s.previewManaPayment(axitCard).blockReason)

        // Choose Form 1 — Predator: immediately resolves Round 2 Start triggers & restores ENEMY priority
        s = CombatEngine.resolveBaronEvolutionChoice(s, BaronEvolutionForm.PREDATOR, rng = Random(16L))
        assertNull(s.pendingBaronEvolutionChoice)
        assertEquals(BaronEvolutionForm.PREDATOR, s.baron6StarEvolutionForm)
        assertEquals(PriorityHolder.ENEMY, s.priorityHolder)
        // e_high_pow took 2 (Baron R1 End strike) -> 3 HP, then 2 (half of 3 rounded up) + 3 skill AOE -> dead
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_high_pow" })
        // e_tank took 2 (Baron R1 End strike) + 2 (4★ pings from Lv2 Baron + R2 Void Grub) + 3 (6★ Predator AOE skill) + 1 (R2 Void Grub summon ping) -> 10 - 8 = 2
        assertEquals(2, s.enemyBoard.first { it.instanceId == "e_tank" }.health)

        val inspectBaron = CardInspectionHelper.fromBoardUnit(s.playerBoard.first { it.instanceId == "p_baron" }, s)
        assertTrue(inspectBaron.modifiers.any { it.title == "Tiến Hóa 6★" && it.testTag == "unit_inspect_baron_evolution" })
    }

    @Test
    fun `baron 6 star Form 2 Omniscient stuns strongest enemy and debuffs all enemies -3-0 for round only`() {
        val logs = mutableListOf<String>()
        val baronTmpl = CardCatalog.getCard("card_champ_baron_nashor")
        val bearTmpl = CardCatalog.getCard("card_badgerbear")
        val lv1Baron = UnitOnBoard("p_baron", baronTmpl, true, 2, 200, 200, emptySet())
        val strongestEnemy = UnitOnBoard("e_strong", bearTmpl, false, 8, 8, 8, emptySet())
        val weakerEnemy = UnitOnBoard("e_weak", bearTmpl, false, 4, 6, 6, emptySet())

        var s = baseState(
            playerBoard = listOf(lv1Baron),
            enemyBoard = listOf(strongestEnemy, weakerEnemy),
            round = 1
        ).copy(starLevel = 6)

        // Level up Baron directly (mid-round) -> opens choice
        s = ChampionLevelUpEngine.levelUpSpecificChampion(s, "p_baron", logs)
        assertNotNull(s.pendingBaronEvolutionChoice)
        assertFalse(s.pendingBaronEvolutionChoice!!.triggerRoundStartOnSelect)

        // Choose Form 2 — Omniscient
        s = CombatEngine.resolveBaronEvolutionChoice(s, BaronEvolutionForm.OMNISCIENT, rng = Random(17L))
        assertEquals(BaronEvolutionForm.OMNISCIENT, s.baron6StarEvolutionForm)
        assertFalse(s.enemyBoard.first { it.instanceId == "e_strong" }.isStunned)

        // Round 2 Start: e_strong stunned, both enemies get -3|-0 for Round 2 (effectivePower 5 and 1), no AGITATED
        s = RoundEngine.advanceToNextRound(s, logs, Random(17L))
        val strongR2 = s.enemyBoard.first { it.instanceId == "e_strong" }
        val weakR2 = s.enemyBoard.first { it.instanceId == "e_weak" }
        assertTrue(strongR2.isStunned)
        assertEquals(3, strongR2.roundPowerDebuff)
        assertEquals(5, strongR2.effectivePower)
        assertEquals(3, weakR2.roundPowerDebuff)
        assertEquals(1, weakR2.effectivePower)
        assertFalse(Keyword.AGITATED in strongR2.keywords)

        // Cleanup at end of round clears roundPowerDebuff and stun cleanly; next round reapplies
        val afterCleanup = RoundEngine.advanceToNextRound(
            s.copy(
                // Swap out enemy board briefly so we verify old stun/debuff don't stack permanently: power still 8-3=5 and 4-3=1
                baron6StarEvolutionForm = BaronEvolutionForm.PREDATOR // only check roundPowerDebuff reset if 6★ didn't reapply
            ),
            logs,
            Random(17L)
        )
        assertEquals(0, afterCleanup.enemyBoard.first { it.instanceId == "e_weak" }.roundPowerDebuff)
    }

    @Test
    fun `baron 6 star Form 3 Territorial grants Overwhelm permanently and rotates random keywords without consecutive repeat`() {
        val logs = mutableListOf<String>()
        val baronTmpl = CardCatalog.getCard("card_champ_baron_nashor")
        val cithriaTmpl = CardCatalog.getCard("card_cithria")
        val lv1Baron = UnitOnBoard("p_baron", baronTmpl, true, 2, 200, 200, emptySet())
        val ally = UnitOnBoard("p_ally", cithriaTmpl, true, 2, 5, 5, emptySet())
        val secondBaronHand = RoundEngine.createHandInstance(baronTmpl)

        var s = baseState(
            playerBoard = listOf(lv1Baron, ally),
            enemyBoard = emptyList(),
            round = 1
        ).copy(
            starLevel = 6,
            playerHand = listOf(secondBaronHand)
        )

        s = ChampionLevelUpEngine.levelUpSpecificChampion(s, "p_baron", logs)
        s = CombatEngine.resolveBaronEvolutionChoice(s, BaronEvolutionForm.TERRITORIAL, rng = Random(18L))

        val evolvedBaron = s.playerBoard.first { it.instanceId == "p_baron" }
        assertTrue(Keyword.OVERWHELM in evolvedBaron.keywords)

        // Inspect Lv2 Baron copy in hand reflects OVERWHELM under Territorial
        val handInspect = CardInspectionHelper.fromHandCard(secondBaronHand, s)
        assertTrue(Keyword.OVERWHELM in handInspect.keywords)

        val allowedPool = setOf(
            Keyword.ELUSIVE,
            Keyword.LIFESTEAL,
            Keyword.DOUBLE_ATTACK,
            Keyword.OVERWHELM
        )
        val pickedHistory = mutableListOf<Keyword>()
        repeat(6) {
            s = RoundEngine.advanceToNextRound(s, logs, Random(18L + it))
            val picked = s.baronTerritorialLastKeyword
            assertNotNull(picked)
            assertTrue(picked!! in allowedPool)
            if (pickedHistory.isNotEmpty()) {
                assertFalse("Keyword $picked repeated consecutively!", picked == pickedHistory.last())
            }
            pickedHistory += picked

            val liveBaron = s.playerBoard.first { it.instanceId == "p_baron" }
            val liveAlly = s.playerBoard.first { it.instanceId == "p_ally" }
            assertTrue(Keyword.OVERWHELM in liveBaron.keywords)
            assertTrue(picked in liveBaron.keywords)
            assertTrue(picked in liveAlly.keywords)
            // No other territorial keywords linger on ally from previous round
            val lingering = (allowedPool - picked).filter { it in liveAlly.keywords }
            assertTrue("Ally kept stale territorial keywords $lingering", lingering.isEmpty())
        }
    }

    @Test
    fun `baron 6 star evolution forms map to distinct card artworks and inspection details`() {
        val formPortraits = BaronEvolutionForm.entries.map { baronEvolutionPortraitRes(it) }
        assertEquals(3, formPortraits.toSet().size)
        assertEquals(R.drawable.img_baron_san_moi, baronEvolutionPortraitRes(BaronEvolutionForm.PREDATOR))
        assertEquals(R.drawable.img_baron_toan_tri, baronEvolutionPortraitRes(BaronEvolutionForm.OMNISCIENT))
        assertEquals(R.drawable.img_baron_lanh_tho, baronEvolutionPortraitRes(BaronEvolutionForm.TERRITORIAL))

        // Lv1 Baron always keeps base portrait regardless of evolution form
        assertEquals(
            R.drawable.img_baron_nashor,
            championPortraitRes("card_champ_baron_nashor", isLeveledUp = false, baronEvolutionForm = BaronEvolutionForm.PREDATOR)
        )
        // Lv2 Baron switches to selected evolution form artwork
        BaronEvolutionForm.entries.forEach { form ->
            assertEquals(
                baronEvolutionPortraitRes(form),
                championPortraitRes("card_champ_baron_nashor", isLeveledUp = true, baronEvolutionForm = form)
            )
        }

        // Player Lv2 board Baron uses evolution art; enemy boss Baron remains base Baron art
        val playerBaronTmpl = CardCatalog.getCard("card_champ_baron_nashor")
        val enemyBossTmpl = CardCatalog.getCard("card_baron_nashor")
        val playerLv2Baron = UnitOnBoard(
            instanceId = "p_baron",
            template = playerBaronTmpl,
            ownerIsPlayer = true,
            power = 3,
            health = 220,
            maxHealth = 220,
            keywords = emptySet(),
            isLeveledUp = true
        )
        val enemyBossBaron = UnitOnBoard(
            instanceId = "e_baron",
            template = enemyBossTmpl,
            ownerIsPlayer = false,
            power = 10,
            health = 200,
            maxHealth = 200,
            keywords = emptySet(),
            isLeveledUp = true
        )
        assertEquals(
            R.drawable.img_baron_toan_tri,
            unitPortraitRes(playerLv2Baron, BaronEvolutionForm.OMNISCIENT)
        )
        assertEquals(
            R.drawable.img_baron_nashor,
            unitPortraitRes(enemyBossBaron, BaronEvolutionForm.OMNISCIENT)
        )

        // Inspection model exposes active evolution form + Vietnamese title/subtitle in description
        val handCard = RoundEngine.createHandInstance(playerBaronTmpl)
        val evolvedState = baseState(playerBoard = listOf(playerLv2Baron)).copy(
            starLevel = 6,
            playerHand = listOf(handCard),
            leveledUpPlayerChampionIds = setOf("card_champ_baron_nashor"),
            baron6StarEvolutionForm = BaronEvolutionForm.TERRITORIAL
        )
        val boardInspect = CardInspectionHelper.fromBoardUnit(playerLv2Baron, evolvedState)
        assertEquals(BaronEvolutionForm.TERRITORIAL, boardInspect.baronEvolutionForm)
        assertTrue(boardInspect.description.contains(BaronEvolutionForm.TERRITORIAL.shortName))
        assertTrue(boardInspect.description.contains(BaronEvolutionForm.TERRITORIAL.subtitle))

        val handInspect = CardInspectionHelper.fromHandCard(handCard, evolvedState)
        assertEquals(BaronEvolutionForm.TERRITORIAL, handInspect.baronEvolutionForm)
        assertTrue(handInspect.description.contains(BaronEvolutionForm.TERRITORIAL.shortName))
    }

    @Test
    fun `baron deck cards have correct metadata artwork and full frame registration`() {
        val deckIds = listOf(
            "card_bo_gai_hu_khong",
            "card_xuc_tu_lanh_tho",
            "card_ky_sinh",
            "card_an_mon",
            "card_be_cong_khong_gian",
            "card_su_gia_khe_nut",
            "card_au_trung_hu_khong",
            "card_noi_kinh_hoang_an_minh",
            "card_champ_baron_nashor"
        )
        deckIds.forEach { id ->
            val card = CardCatalog.findCardOrNull(id)
            assertNotNull("Missing card $id", card)
            assertNotNull("Missing artwork for $id", cardPortraitRes(id))
            assertTrue("Expected full frame art for $id", isFullFrameCardArt(id))
        }

        val bug = CardCatalog.getCard("card_bo_gai_hu_khong")
        assertEquals(Region.SHURIMA, bug.region)
        assertEquals(2, bug.cost)
        assertEquals(0, bug.basePower)
        assertEquals(4, bug.baseHealth)
        assertEquals(setOf(Keyword.VOID, Keyword.TOUGH), bug.keywords)

        val tendril = CardCatalog.getCard("card_xuc_tu_lanh_tho")
        assertEquals(Region.SHURIMA, tendril.region)
        assertEquals(2, tendril.cost)
        assertEquals(3, tendril.basePower)
        assertEquals(2, tendril.baseHealth)
        assertEquals(setOf(Keyword.CHALLENGER), tendril.keywords)

        val parasite = CardCatalog.getCard("card_ky_sinh")
        assertEquals(Region.SHURIMA, parasite.region)
        assertEquals(3, parasite.cost)
        assertEquals(3, parasite.basePower)
        assertEquals(3, parasite.baseHealth)
        assertEquals(setOf(Keyword.LIFESTEAL), parasite.keywords)

        val anMon = CardCatalog.getCard("card_an_mon")
        assertEquals(Region.RUNETERRA, anMon.region)
        assertEquals(3, anMon.cost)
        assertEquals(SpellSpeed.FAST, anMon.spellSpeed)
        assertEquals(CardEffectType.AN_MON_CORRODE, anMon.effectType)

        val beCong = CardCatalog.getCard("card_be_cong_khong_gian")
        assertEquals(Region.BANDLE_CITY, beCong.region)
        assertEquals(5, beCong.cost)
        assertEquals(SpellSpeed.FAST, beCong.spellSpeed)
        assertEquals(CardEffectType.BE_CONG_KHONG_GIAN_STUN, beCong.effectType)

        val herald = CardCatalog.getCard("card_su_gia_khe_nut")
        assertEquals(Region.RUNETERRA, herald.region)
        assertEquals(6, herald.cost)
        assertEquals(10, herald.basePower)
        assertEquals(4, herald.baseHealth)
        assertEquals(setOf(Keyword.VOID, Keyword.OVERWHELM), herald.keywords)
    }

    @Test
    fun `bo gai hu khong damages enemy attackers for their power and exits cleanly if all die`() {
        val bugTmpl = CardCatalog.getCard("card_bo_gai_hu_khong")
        val cithria = CardCatalog.getCard("card_cithria")
        val bear = CardCatalog.getCard("card_badgerbear")

        val playerBug = UnitOnBoard(
            instanceId = "p_bug",
            template = bugTmpl,
            ownerIsPlayer = true,
            power = 0,
            health = 4,
            maxHealth = 4,
            keywords = bugTmpl.keywords
        )
        val eStrongFragile = UnitOnBoard(
            instanceId = "e_fragile",
            template = bear,
            ownerIsPlayer = false,
            power = 4,
            health = 3,
            maxHealth = 3,
            keywords = emptySet()
        )
        val eTank = UnitOnBoard(
            instanceId = "e_tank",
            template = cithria,
            ownerIsPlayer = false,
            power = 2,
            health = 5,
            maxHealth = 5,
            keywords = emptySet()
        )

        var s = baseState(
            playerBoard = listOf(playerBug),
            enemyBoard = listOf(eStrongFragile, eTank)
        ).copy(starLevel = 2)
        s = CombatResolutionEngine.startFreeAttack(
            state = s,
            attackerIds = listOf("e_fragile", "e_tank"),
            playerIsAttacking = false
        )
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_fragile" })
        assertEquals(1, s.playerBoard.count { it.template.id == "card_au_trung_hu_khong" })
        val liveTank = s.enemyBoard.first { it.instanceId == "e_tank" }
        // 5 HP - 2 dmg (Bo Gai) - 1 dmg (Void Grub summoned from Void kill) = 2 HP
        assertEquals(2, liveTank.health)
        assertEquals(listOf("e_tank"), s.attackingUnitIds)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, s.phase)

        var sAllDie = baseState(
            playerBoard = listOf(playerBug),
            enemyBoard = listOf(eStrongFragile)
        ).copy(
            enemyMana = 0,
            enemyHasAttackToken = true,
            priorityHolder = PriorityHolder.ENEMY
        )
        sAllDie = EnemyAIController.executeTurn(sAllDie)
        assertTrue(sAllDie.enemyBoard.none { it.instanceId == "e_fragile" })
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, sAllDie.phase)
        assertFalse(sAllDie.enemyHasAttackToken)
        assertEquals(PriorityHolder.PLAYER, sAllDie.priorityHolder)
    }

    @Test
    fun `xuc tu lanh tho grants vulnerable on summon and ky sinh heals nexus via lifesteal`() {
        val bear = CardCatalog.getCard("card_badgerbear")
        val e1 = UnitOnBoard(
            instanceId = "e1",
            template = bear,
            ownerIsPlayer = false,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val logs = mutableListOf<String>()
        var s = baseState(enemyBoard = listOf(e1)).copy(playerNexusHp = 20, playerMaxHp = 30)

        val (afterTendril, _) = SpellResolver.summonPlayerUnit(
            s,
            RoundEngine.createHandInstance(CardCatalog.getCard("card_xuc_tu_lanh_tho")),
            logs
        )
        s = afterTendril
        assertTrue(Keyword.VULNERABLE in s.enemyBoard.single { it.instanceId == "e1" }.keywords)

        val parasiteUnit = UnitOnBoard(
            instanceId = "p_parasite",
            template = CardCatalog.getCard("card_ky_sinh"),
            ownerIsPlayer = true,
            power = 3,
            health = 3,
            maxHealth = 3,
            keywords = setOf(Keyword.LIFESTEAL)
        )
        s = CombatResolutionEngine.performNonCombatStrike(
            state = s.copy(playerBoard = listOf(parasiteUnit)),
            strikerId = "p_parasite",
            strikerIsPlayer = true,
            targetId = "e1",
            targetIsEnemy = true,
            logs = logs
        )
        assertEquals(23, s.playerNexusHp)
    }

    @Test
    fun `an mon damages reduces power permanently and grants spellshield on kill same round`() {
        val bear = CardCatalog.getCard("card_badgerbear")
        val ally = UnitOnBoard(
            instanceId = "p_ally",
            template = bear,
            ownerIsPlayer = true,
            power = 3,
            health = 4,
            maxHealth = 4,
            keywords = emptySet()
        )
        val eSurvive = UnitOnBoard(
            instanceId = "e_survive",
            template = bear,
            ownerIsPlayer = false,
            power = 4,
            health = 5,
            maxHealth = 5,
            keywords = emptySet()
        )
        val eLow = UnitOnBoard(
            instanceId = "e_low",
            template = CardCatalog.getCard("card_cithria"),
            ownerIsPlayer = false,
            power = 2,
            health = 2,
            maxHealth = 2,
            keywords = emptySet()
        )
        val eShield = UnitOnBoard(
            instanceId = "e_shield",
            template = bear,
            ownerIsPlayer = false,
            power = 4,
            health = 4,
            maxHealth = 4,
            keywords = setOf(Keyword.SPELLSHIELD),
            hasSpellShield = true
        )

        val anMon = CardCatalog.getCard("card_an_mon")
        val logs = mutableListOf<String>()
        var s = baseState(
            playerBoard = listOf(ally),
            enemyBoard = listOf(eSurvive, eLow, eShield)
        )

        fun castAnMon(state: CombatState, targetId: String): CombatState {
            val card = RoundEngine.createHandInstance(anMon)
            val prepped = state.copy(
                playerHand = listOf(card),
                playerMana = 10,
                priorityHolder = PriorityHolder.PLAYER,
                phase = CombatPhase.MAIN_ACTION_PHASE
            )
            return CombatEngine.resolveSpellStack(
                CombatEngine.playCardFromHand(prepped, card.instanceId, targetUnitId = targetId)
            )
        }

        // 1) Survive -> -2 HP (5->3), -2|-0 power (4->2), marked for SpellShield when killed this round
        s = castAnMon(s, "e_survive")
        val damaged = s.enemyBoard.first { it.instanceId == "e_survive" }
        assertEquals(2, damaged.effectivePower)
        assertEquals(3, damaged.health)
        assertEquals(1, damaged.corrodeMarkForPlayerStacks)
        assertFalse(s.playerBoard.first().hasSpellShield)

        s = CombatResolutionEngine.damageUnit(s, "e_survive", isEnemy = true, damage = 5, isSpell = false, logs = logs)
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_survive" })
        assertTrue(s.playerBoard.first().hasSpellShield)
        assertTrue(Keyword.SPELLSHIELD in s.playerBoard.first().keywords)

        // 2) Immediate lethal kill -> immediately grants ally SpellShield
        s = s.copy(playerBoard = listOf(ally.copy(hasSpellShield = false, keywords = emptySet())))
        s = castAnMon(s, "e_low")
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_low" })
        assertTrue(s.playerBoard.first().hasSpellShield)

        // 3) SpellShield absorbs An Mon -> no power loss, no corrode mark
        s = s.copy(playerBoard = listOf(ally.copy(hasSpellShield = false, keywords = emptySet())))
        s = castAnMon(s, "e_shield")
        val postShield = s.enemyBoard.first { it.instanceId == "e_shield" }
        assertFalse(postShield.hasSpellShield)
        assertEquals(4, postShield.effectivePower)
        assertEquals(0, postShield.corrodeMarkForPlayerStacks)

        // 4) Corrode mark expires at end of round (next round death does NOT grant SpellShield)
        s = castAnMon(s, "e_shield")
        val corrodedThenNextRound = RoundEngine.advanceToNextRound(s, logs)
        val enemyRound2 = corrodedThenNextRound.enemyBoard.first { it.instanceId == "e_shield" }
        assertEquals(2, enemyRound2.effectivePower)
        assertEquals(0, enemyRound2.corrodeMarkForPlayerStacks)
        val afterKillR2 = CombatResolutionEngine.damageUnit(corrodedThenNextRound, "e_shield", isEnemy = true, damage = 10, isSpell = false, logs = logs)
        assertFalse(afterKillR2.playerBoard.first().hasSpellShield)
    }

    @Test
    fun `be cong khong gian stuns selected enemy and all 2 or less power enemies`() {
        val bear = CardCatalog.getCard("card_badgerbear")
        val bigEnemy = UnitOnBoard("e_big", bear, ownerIsPlayer = false, power = 5, health = 5, maxHealth = 5, keywords = emptySet())
        val weakEnemy1 = UnitOnBoard("e_weak1", bear, ownerIsPlayer = false, power = 2, health = 3, maxHealth = 3, keywords = emptySet())
        val weakEnemy2 = UnitOnBoard("e_weak2", bear, ownerIsPlayer = false, power = 0, health = 2, maxHealth = 2, keywords = emptySet())
        val mediumEnemy = UnitOnBoard("e_mid", bear, ownerIsPlayer = false, power = 3, health = 3, maxHealth = 3, keywords = emptySet())

        val spellCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_be_cong_khong_gian"))
        var s = baseState(enemyBoard = listOf(bigEnemy, weakEnemy1, weakEnemy2, mediumEnemy))
            .copy(playerHand = listOf(spellCard))
        s = CombatEngine.playCardFromHand(s, spellCard.instanceId, targetUnitId = "e_big")
        s = CombatEngine.resolveSpellStack(s)

        assertTrue(s.enemyBoard.first { it.instanceId == "e_big" }.isStunned)
        assertTrue(s.enemyBoard.first { it.instanceId == "e_weak1" }.isStunned)
        assertTrue(s.enemyBoard.first { it.instanceId == "e_weak2" }.isStunned)
        assertFalse(s.enemyBoard.first { it.instanceId == "e_mid" }.isStunned)
    }

    @Test
    fun `su gia khe nut free attacks on play and at round start without spending attack token`() {
        val heraldCard = RoundEngine.createHandInstance(CardCatalog.getCard("card_su_gia_khe_nut"))
        val logs = mutableListOf<String>()
        var s = baseState().copy(
            playerMana = 10,
            playerMaxMana = 10,
            playerHasAttackToken = true,
            playerHand = listOf(heraldCard)
        )

        s = CombatEngine.playCardFromHand(s, heraldCard.instanceId)
        assertEquals(1, s.playerBoard.count { it.template.id == "card_su_gia_khe_nut" })
        assertTrue(s.isFreeAttack)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, s.phase)
        assertTrue(s.playerHasAttackToken)
        assertEquals(PriorityHolder.ENEMY, s.priorityHolder)

        s = EnemyAIController.executeTurn(s)
        s = CombatResolutionEngine.commitPlayerBlock(s)
        assertEquals(CombatPhase.MAIN_ACTION_PHASE, s.phase)
        assertEquals(20, s.enemyNexusHp)
        assertTrue(s.playerHasAttackToken)

        s = RoundEngine.advanceToNextRound(s, logs)
        assertEquals(2, s.round)
        assertTrue(s.isFreeAttack)
        assertEquals(CombatPhase.COMBAT_DECLARE_BLOCK_PHASE, s.phase)
        assertEquals(1, s.attackingUnitIds.size)
        assertFalse(s.playerHasAttackToken)
        assertTrue(s.enemyHasAttackToken)
    }

    @Test
    fun `au trung hu khong pings weakest enemy on summon and attack and discounts baron on slay or once per round death`() {
        val grubTmpl = CardCatalog.getCard("card_au_trung_hu_khong")
        val cithria = CardCatalog.getCard("card_cithria")
        val baronInHand = RoundEngine.createHandInstance(CardCatalog.getCard("card_champ_baron_nashor"))

        val eWeak = UnitOnBoard("e_weak", cithria, ownerIsPlayer = false, power = 1, health = 2, maxHealth = 2, keywords = emptySet())
        val eStrong = UnitOnBoard("e_strong", cithria, ownerIsPlayer = false, power = 5, health = 5, maxHealth = 5, keywords = emptySet())
        val logs = mutableListOf<String>()

        var s = baseState(enemyBoard = listOf(eWeak, eStrong)).copy(
            playerHand = listOf(baronInHand)
        )

        val (afterSummon, grubId) = SpellResolver.summonPlayerUnit(
            s,
            RoundEngine.createHandInstance(grubTmpl),
            logs
        )
        s = afterSummon
        assertNotNull(grubId)
        assertEquals(1, s.enemyBoard.first { it.instanceId == "e_weak" }.health)
        assertEquals(0, s.baronCostReductionEverywhere)
        assertEquals(9, s.effectivePlayCost(s.playerHand.first()))

        s = CombatResolutionEngine.startFreeAttack(s, listOf(grubId!!), playerIsAttacking = true, logs = logs)
        assertNull(s.enemyBoard.firstOrNull { it.instanceId == "e_weak" })
        assertEquals(1, s.baronCostReductionEverywhere)
        assertEquals(8, s.effectivePlayCost(s.playerHand.first()))

        val secondGrub = UnitOnBoard("p_grub_2", grubTmpl, ownerIsPlayer = true, power = 1, health = 2, maxHealth = 2, keywords = grubTmpl.keywords)
        s = s.copy(playerBoard = s.playerBoard + secondGrub)
        s = CombatResolutionEngine.damageUnit(s, grubId, isEnemy = false, damage = 5, isSpell = false, logs = logs)
        assertEquals(2, s.baronCostReductionEverywhere)
        assertTrue(s.voidGrubDeathBaronDiscountUsedThisRound)
        assertEquals(7, s.effectivePlayCost(s.playerHand.first()))

        s = CombatResolutionEngine.damageUnit(s, "p_grub_2", isEnemy = false, damage = 5, isSpell = false, logs = logs)
        assertEquals(2, s.baronCostReductionEverywhere)

        s = RoundEngine.advanceToNextRound(s, logs)
        assertFalse(s.voidGrubDeathBaronDiscountUsedThisRound)
        val thirdGrub = UnitOnBoard("p_grub_3", grubTmpl, ownerIsPlayer = true, power = 1, health = 2, maxHealth = 2, keywords = grubTmpl.keywords)
        s = s.copy(playerBoard = s.playerBoard + thirdGrub)
        s = CombatResolutionEngine.damageUnit(s, "p_grub_3", isEnemy = false, damage = 5, isSpell = false, logs = logs)
        assertEquals(3, s.baronCostReductionEverywhere)
        assertEquals(6, s.effectivePlayCost(s.playerHand.first { it.template.id == "card_champ_baron_nashor" }))
    }
}


