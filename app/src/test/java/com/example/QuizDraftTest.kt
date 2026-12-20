package com.example

import androidx.test.core.app.ApplicationProvider
import com.example.core.session.AuthUser
import com.example.core.session.SessionManager
import com.example.feature.beautyprofile.data.remote.BeautyProfileApi
import com.example.feature.beautyprofile.data.remote.BeautyProfileDto
import com.example.feature.beautyprofile.data.remote.StoreBeautyProfileDto
import com.example.core.network.DataEnvelope
import com.example.feature.product.domain.model.AppSettings
import com.example.feature.product.domain.model.Brand
import com.example.feature.product.domain.model.Category
import com.example.feature.product.domain.model.FilterOptions
import com.example.feature.product.domain.model.HomeSection
import com.example.feature.product.domain.model.Product
import com.example.feature.product.domain.model.ProductPage
import com.example.feature.product.domain.model.ProductQuery
import com.example.feature.product.domain.repository.ProductRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import com.example.feature.quiz.QuizAnswers
import com.example.feature.quiz.QuizDraft
import com.example.feature.quiz.QuizDraftStore
import com.example.feature.quiz.QuizViewModel
import com.example.feature.routine.data.RoutineApi
import com.example.feature.routine.data.RoutineRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A guest's quiz answers survive a restart and go to the account at sign-in. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class QuizDraftTest {

    private val context get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val dispatcher = StandardTestDispatcher()

    private lateinit var store: QuizDraftStore
    private lateinit var session: SessionManager
    private val saved = mutableListOf<StoreBeautyProfileDto>()

    private val profileApi = object : BeautyProfileApi {
        override suspend fun getProfile() = DataEnvelope(BeautyProfileDto())
        override suspend fun storeProfile(request: StoreBeautyProfileDto): DataEnvelope<BeautyProfileDto> {
            saved += request
            return DataEnvelope(BeautyProfileDto())
        }
    }

    /** Matching is not under test: product calls fail, which the quiz tolerates. */
    private val failingProducts = object : ProductRepository {
        private val offline = IllegalStateException("offline")
        override suspend fun getProducts(query: ProductQuery) = Result.failure<ProductPage>(offline)
        override suspend fun getProductDetails(id: String) = Result.failure<Product>(offline)
        override suspend fun getHomeSections() = Result.failure<List<HomeSection>>(offline)
        override suspend fun getNewArrivals() = Result.failure<List<Product>>(offline)
        override suspend fun getBestSellers() = Result.failure<List<Product>>(offline)
        override suspend fun getHomeCategories() = Result.failure<List<Category>>(offline)
        override suspend fun getHomeBrands() = Result.failure<List<Brand>>(offline)
        override suspend fun getFilterOptions() = Result.failure<FilterOptions>(offline)
        override suspend fun getSettings() = Result.failure<AppSettings>(offline)
        override fun getFavorites(): Flow<List<Product>> = emptyFlow()
        override suspend fun addFavorite(product: Product) = Unit
        override suspend fun removeFavorite(productId: String) = Unit
        override fun isFavorite(productId: String): Flow<Boolean> = emptyFlow()
        override suspend fun syncWishlist() = Unit
        override suspend fun clearFavorites() = Unit
    }

    private val failingRoutines = RoutineRepository(object : RoutineApi {
        override suspend fun getRoutines(target: String?, skinTypeIds: List<Int>?, skinConcernIds: List<Int>?, limit: Int?) =
            throw IllegalStateException("offline")

        override suspend fun getRoutine(slug: String) = throw IllegalStateException("offline")
    })

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        context.getSharedPreferences("safsafah_quiz_draft", 0).edit().clear().commit()
        context.getSharedPreferences("safsafah_session", 0).edit().clear().commit()
        store = QuizDraftStore(context)
        session = SessionManager(context)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = QuizViewModel(failingProducts, profileApi, failingRoutines, store, session)

    @Test
    fun `a draft is written and read back whole`() {
        val answers = QuizAnswers(
            skinTypeId = 3, concernIds = setOf(1, 4), preferredIds = setOf(9), avoidedIds = setOf(12, 13), allergies = "fragrance"
        )
        store.write(QuizDraft(answers, step = 2, finished = true))

        val draft = store.read()!!
        assertEquals(answers, draft.answers)
        assertEquals(2, draft.step)
        assertTrue(draft.finished)
    }

    @Test
    fun `an unfinished answer set is never read as finished`() {
        store.write(QuizDraft(QuizAnswers(skinTypeId = 3), step = 1, finished = true))
        assertFalse(store.read()!!.finished)
    }

    @Test
    fun `clearing leaves nothing`() {
        store.write(QuizDraft(QuizAnswers(skinTypeId = 3), 0, false))
        store.clear()
        assertNull(store.read())
    }

    @Test
    fun `answers given as a guest are kept on the phone`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.toggleConcern(4)
        vm.togglePreferred(9)

        val draft = store.read()!!
        assertEquals(setOf(4), draft.answers.concernIds)
        assertEquals(setOf(9), draft.answers.preferredIds)
        assertFalse(draft.finished)
    }

    @Test
    fun `a finished guest quiz reopens on its results`() = runTest(dispatcher) {
        val first = viewModel()
        first.selectSkinType(3)
        first.toggleConcern(4)
        first.finish()
        advanceUntilIdle()

        assertTrue(first.uiState.value.showResults)
        assertTrue(saved.isEmpty())

        val reopened = viewModel()
        assertTrue(reopened.uiState.value.showResults)
        assertEquals(3, reopened.uiState.value.answers.skinTypeId)
        assertEquals(setOf(4), reopened.uiState.value.answers.concernIds)
    }

    @Test
    fun `signing in sends the waiting answers once and clears them`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.selectSkinType(3)
        vm.toggleConcern(4)
        vm.finish()
        advanceUntilIdle()
        assertTrue(saved.isEmpty())

        session.saveSession("token", AuthUser(id = 1, name = "N", email = "n@example.com", mobile = "01"))
        advanceUntilIdle()

        assertEquals(1, saved.size)
        assertEquals(3, saved.single().skinTypeId)
        assertEquals(listOf(4), saved.single().skinConcernIds)
        assertTrue(vm.uiState.value.saved)
        assertNull(store.read())
    }

    @Test
    fun `signing in with a quiz still in progress sends nothing`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.selectSkinType(3)
        advanceUntilIdle()

        session.saveSession("token", AuthUser(id = 1, name = "N", email = "n@example.com", mobile = "01"))
        advanceUntilIdle()

        assertTrue(saved.isEmpty())
        assertEquals(3, store.read()!!.answers.skinTypeId)
    }

    @Test
    fun `retaking the quiz forgets the draft`() = runTest(dispatcher) {
        val vm = viewModel()
        vm.selectSkinType(3)
        vm.toggleConcern(4)
        vm.finish()
        vm.retake()
        advanceUntilIdle()

        assertNull(store.read())
        assertFalse(vm.uiState.value.showResults)
    }
}
