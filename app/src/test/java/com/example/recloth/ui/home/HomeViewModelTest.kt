package com.example.recloth.ui.home

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import com.example.recloth.data.auth.AuthRepository
import com.example.recloth.data.auth.AuthUser
import com.example.recloth.data.auth.SignInResult
import com.example.recloth.data.catalog.Category
import com.example.recloth.data.catalog.Product
import com.example.recloth.data.catalog.ProductSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun product(brand: String) = Product("$brand|u", brand, "https://img/$brand", 10)

    private class FakeAuth(user: AuthUser? = null) : AuthRepository {
        override val isSignInAvailable = true
        val user = MutableStateFlow(user)
        override val currentUser: StateFlow<AuthUser?> = this.user
        var signOutCalls = 0
        override suspend fun signIn(activityContext: Context) = SignInResult.Success
        override fun signOut() {
            signOutCalls++
            user.value = null
        }
    }

    @Test
    fun `loads the default category on start`() = runTest {
        val vm = HomeViewModel(SavedStateHandle(), { listOf(product(it.name)) }, FakeAuth())
        val state = vm.uiState.value
        assertEquals(Category.Default, state.category)
        assertEquals(ProductsState.Loaded(listOf(product(Category.Default.name))), state.products)
    }

    @Test
    fun `restores the selected category after process death`() = runTest {
        val saved = SavedStateHandle(mapOf(HomeViewModel.KEY_CATEGORY to Category.Sarees.name))
        val vm = HomeViewModel(saved, { listOf(product(it.name)) }, FakeAuth())
        assertEquals(Category.Sarees, vm.uiState.value.category)
    }

    @Test
    fun `ignores an unknown saved category`() = runTest {
        val saved = SavedStateHandle(mapOf(HomeViewModel.KEY_CATEGORY to "Hats"))
        val vm = HomeViewModel(saved, { emptyList() }, FakeAuth())
        assertEquals(Category.Default, vm.uiState.value.category)
    }

    @Test
    fun `selecting a category loads it and saves it`() = runTest {
        val saved = SavedStateHandle()
        val vm = HomeViewModel(saved, { listOf(product(it.name)) }, FakeAuth())
        vm.selectCategory(Category.Shoes)
        assertEquals(Category.Shoes, vm.uiState.value.category)
        assertEquals(ProductsState.Loaded(listOf(product("Shoes"))), vm.uiState.value.products)
        assertEquals(Category.Shoes.name, saved[HomeViewModel.KEY_CATEGORY])
    }

    @Test
    fun `a failed load shows an error and retry recovers`() = runTest {
        var fail = true
        val source = ProductSource { if (fail) error("disk on fire") else listOf(product("ok")) }
        val vm = HomeViewModel(SavedStateHandle(), source, FakeAuth())
        assertEquals(ProductsState.Error, vm.uiState.value.products)

        fail = false
        vm.retry()
        assertEquals(ProductsState.Loaded(listOf(product("ok"))), vm.uiState.value.products)
    }

    @Test
    fun `reselecting the failed category retries`() = runTest {
        var fail = true
        val source = ProductSource { if (fail) error("boom") else listOf(product("ok")) }
        val vm = HomeViewModel(SavedStateHandle(), source, FakeAuth())
        fail = false
        vm.selectCategory(Category.Default)
        assertEquals(ProductsState.Loaded(listOf(product("ok"))), vm.uiState.value.products)
    }

    @Test
    fun `a slow earlier load can't overwrite a newer selection`() = runTest {
        val slowShirts = CompletableDeferred<List<Product>>()
        val source = ProductSource { category ->
            if (category == Category.Shirts) slowShirts.await() else listOf(product(category.name))
        }
        val vm = HomeViewModel(SavedStateHandle(), source, FakeAuth())
        vm.selectCategory(Category.Jeans)
        slowShirts.complete(listOf(product("Shirts")))

        assertEquals(Category.Jeans, vm.uiState.value.category)
        assertEquals(ProductsState.Loaded(listOf(product("Jeans"))), vm.uiState.value.products)
    }

    @Test
    fun `sign out delegates to auth`() = runTest {
        val auth = FakeAuth(AuthUser("1", "Alex", null))
        val vm = HomeViewModel(SavedStateHandle(), { emptyList() }, auth)
        vm.signOut()
        assertEquals(1, auth.signOutCalls)
        assertNull(vm.user.value)
    }
}
