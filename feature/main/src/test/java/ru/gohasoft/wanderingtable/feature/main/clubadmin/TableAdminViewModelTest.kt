package ru.gohasoft.wanderingtable.feature.main.clubadmin

import assertk.assertThat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import ru.gohasoft.wanderingtable.core.domain.model.event.TableReservation
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.gohasoft.wanderingtable.core.domain.Result
import ru.gohasoft.wanderingtable.core.domain.exception.NetworkException
import ru.gohasoft.wanderingtable.core.domain.model.event.ClubTable
import ru.gohasoft.wanderingtable.feature.main.fake.FakeClubTableRepository
import ru.gohasoft.wanderingtable.feature.main.fake.FakeRouter
import ru.gohasoft.wanderingtable.feature.main.screen.clubadmin.TableAdminEvent
import ru.gohasoft.wanderingtable.feature.main.screen.clubadmin.TableAdminViewModel
import ru.gohasoft.wanderingtable.feature.main.screen.clubadmin.TableDialog

@OptIn(ExperimentalCoroutinesApi::class)
class TableAdminViewModelTest {
    @Test
    fun `schedule updates while the add dialog stays open`() = runTest {
        val vm = TableAdminViewModel(FakeRouter(), repo)
        vm.onEvent(TableAdminEvent.OnAddTableClick)
        val dialog = vm.state.value.dialog
        repo.tables = listOf(occupied)
        repo.refresh()
        assertThat(vm.state.value.tables).isEqualTo(listOf(occupied))
        assertThat(vm.state.value.dialog).isEqualTo(dialog)
    }

    private val repo = FakeClubTableRepository()
    private val entry = TableReservation("slot", "a", "first", "Chess", false, Instant.now(), null)
    private val occupied = ClubTable("a", "Oak", "Near the door", listOf(entry))

    @Test
    fun `schedule uses local midnight and maintenance can be open ended`() = runTest {
        val vm = TableAdminViewModel(FakeRouter(), repo)
        val day = LocalDate.now().plusDays(2)
        val zone = ZoneId.systemDefault()
        vm.onEvent(TableAdminEvent.OnDateChanged(day))
        val start = day.atStartOfDay(zone).toInstant()
        assertThat(repo.interval).isEqualTo(start to day.plusDays(1).atStartOfDay(zone).toInstant())
        vm.onEvent(TableAdminEvent.OnMaintainTableClick("a"))
        vm.onEvent(TableAdminEvent.OnMaintenanceIntervalChanged(start, start, false))
        vm.onEvent(TableAdminEvent.OnDialogConfirmClick)
        assertThat(repo.maintained).isEmpty()
        vm.onEvent(TableAdminEvent.OnMaintenanceIntervalChanged(start, start, true))
        vm.onEvent(TableAdminEvent.OnDialogConfirmClick)
        assertThat(repo.maintenance?.first).isEqualTo(start)
        assertThat(repo.maintenance?.second).isNull()
    }

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `real event release requires explicit confirmation targeting the displayed reservation`() = runTest {
        repo.tables = listOf(occupied)
        val vm = TableAdminViewModel(FakeRouter(), repo)
        vm.onEvent(TableAdminEvent.OnReleaseTableClick("a", "slot"))
        assertThat(vm.state.value.dialog).isEqualTo(TableDialog.Release(occupied, entry))
        vm.onEvent(TableAdminEvent.OnDialogDismiss)
        assertThat(repo.releases).isEmpty()
        vm.onEvent(TableAdminEvent.OnReleaseTableClick("a", "slot"))
        repo.tables = listOf(occupied.copy(reservations = listOf(entry.copy(id = "new", eventId = "second"))))
        repo.releaseResult = Result.Error(NetworkException.Conflict())
        vm.onEvent(TableAdminEvent.OnDialogConfirmClick)
        assertThat(repo.releases.single()).isEqualTo(Triple("a", "first", true))
        assertThat(vm.state.value.tables.single().reservations.single().eventId).isEqualTo("second")
        assertThat(vm.state.value.error).isNotNull()
        assertThat(vm.state.value.dialog).isNull()
    }

    @Test
    fun `maintenance is released without confirmation and occupied tables cannot be deleted`() = runTest {
        repo.tables = listOf(occupied.copy(reservations = listOf(entry.copy(eventId = "service", maintenance = true))))
        val vm = TableAdminViewModel(FakeRouter(), repo)
        vm.onEvent(TableAdminEvent.OnDeleteTableClick("a"))
        assertThat(repo.deleted).isEmpty()
        assertThat(repo.maintained).isEmpty()
        vm.onEvent(TableAdminEvent.OnReleaseTableClick("a", "slot"))
        assertThat(vm.state.value.dialog).isNull()
        assertThat(repo.releasedId).isEqualTo("slot")
        assertThat(repo.releases.single()).isEqualTo(Triple("a", "service", false))
    }

    @Test
    fun `add validates a name and preserves description, delete requires confirmation`() = runTest {
        val vm = TableAdminViewModel(FakeRouter(), repo)
        vm.onEvent(TableAdminEvent.OnAddTableClick)
        vm.onEvent(TableAdminEvent.OnTableNameChanged("  "))
        vm.onEvent(TableAdminEvent.OnDialogConfirmClick)
        assertThat(repo.created).isEmpty()
        vm.onEvent(TableAdminEvent.OnTableNameChanged(" Oak "))
        vm.onEvent(TableAdminEvent.OnTableDescriptionChanged(" Window "))
        vm.onEvent(TableAdminEvent.OnDialogConfirmClick)
        assertThat(repo.created.single()).isEqualTo("Oak" to "Window")
        vm.onEvent(TableAdminEvent.OnMaintainTableClick("a"))
        vm.onEvent(TableAdminEvent.OnDialogConfirmClick)
        assertThat(repo.maintained).isEqualTo(listOf("a"))
        vm.onEvent(TableAdminEvent.OnDeleteTableClick("b"))
        assertThat(repo.deleted).isEmpty()
        vm.onEvent(TableAdminEvent.OnDialogConfirmClick)
        assertThat(repo.deleted).isEqualTo(listOf("b"))
    }
}
