package com.example.chefmenumanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// ---------- Data ----------

data class MenuItem(
    val id: Int,
    val name: String,
    val description: String,
    val course: String,
    val price: Double
)

val COURSES = listOf("Starter", "Main", "Dessert", "Drink")

val PrimaryColor = Color(0xFFB5451B)
val DarkColor = Color(0xFF2B2118)
val MutedColor = Color(0xFF7A6A5C)
val BackgroundColor = Color(0xFFFFF8F0)

// ---------- Activity ----------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = PrimaryColor)) {
                ChefApp()
            }
        }
    }
}

// ---------- Main screen ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChefApp() {
    val menu = remember {
        mutableStateListOf(
            MenuItem(1, "Tomato Soup", "Roasted tomato with basil", "Starter", 55.0),
            MenuItem(2, "Grilled Chicken", "Herb chicken with vegetables", "Main", 120.0),
            MenuItem(3, "Chocolate Cake", "Warm cake with ice cream", "Dessert", 65.0)
        )
    }
    var nextId by remember { mutableStateOf(4) }
    var search by remember { mutableStateOf("") }
    var courseFilter by remember { mutableStateOf("All") }
    var showForm by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<MenuItem?>(null) }
    var itemToDelete by remember { mutableStateOf<MenuItem?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showMessage(text: String) {
        scope.launch { snackbarHostState.showSnackbar(text) }
    }

    // Search by name AND filter by course, working together
    val visibleItems = menu.filter { dish ->
        val matchesName = dish.name.contains(search.trim(), ignoreCase = true)
        val matchesCourse = courseFilter == "All" || dish.course == courseFilter
        matchesName && matchesCourse
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BackgroundColor,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Chef's Menu Manager", fontWeight = FontWeight.Bold)
                        Text("Manage your dishes with ease", fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkColor,
                    titleContentColor = Color.White
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingItem = null
                    showForm = true
                },
                containerColor = PrimaryColor,
                contentColor = Color.White
            ) {
                Text("+ Add Item", fontWeight = FontWeight.Bold)
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { StatisticsSection(menu) }

            item {
                SearchAndFilterSection(
                    search = search,
                    onSearchChange = { search = it },
                    courseFilter = courseFilter,
                    onCourseChange = { courseFilter = it },
                    onClear = {
                        search = ""
                        courseFilter = "All"
                    }
                )
            }

            item {
                Text(
                    "Menu (${visibleItems.size} shown)",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkColor
                )
            }

            if (visibleItems.isEmpty()) {
                item {
                    Text(
                        text = if (menu.isEmpty())
                            "Your menu is empty. Tap \"+ Add Item\" to create your first dish."
                        else
                            "No menu items match your search or filter.",
                        color = MutedColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }

            items(visibleItems, key = { it.id }) { dish ->
                MenuItemCard(
                    dish = dish,
                    onEdit = {
                        editingItem = dish
                        showForm = true
                    },
                    onDelete = { itemToDelete = dish }
                )
            }
        }
    }

    // Add / Edit form
    if (showForm) {
        ItemFormDialog(
            existing = editingItem,
            onSave = { name, description, course, price ->
                val current = editingItem
                if (current == null) {
                    menu.add(MenuItem(nextId, name, description, course, price))
                    nextId++
                    showMessage("Menu item added successfully.")
                } else {
                    val index = menu.indexOfFirst { it.id == current.id }
                    if (index >= 0) {
                        menu[index] = current.copy(
                            name = name,
                            description = description,
                            course = course,
                            price = price
                        )
                    }
                    showMessage("Menu item updated successfully.")
                }
                showForm = false
                editingItem = null
            },
            onDismiss = {
                showForm = false
                editingItem = null
            }
        )
    }

    // Delete confirmation
    itemToDelete?.let { dish ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete item") },
            text = { Text("Are you sure you want to delete \"${dish.name}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    menu.removeAll { it.id == dish.id }
                    itemToDelete = null
                    showMessage("\"${dish.name}\" was deleted.")
                }) {
                    Text("Delete", color = Color(0xFFC62828))
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) { Text("Cancel") }
            }
        )
    }
}

// ---------- Reusable components ----------

@Composable
fun StatisticsSection(menu: List<MenuItem>) {
    val total = menu.size
    val average = if (total == 0) 0.0 else menu.sumOf { it.price } / total

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Menu Statistics", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = DarkColor)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("$total", "Total items", Modifier.weight(1f))
            StatCard("R" + String.format("%.2f", average), "Average price", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            COURSES.forEach { course ->
                StatCard(
                    "${menu.count { it.course == course }}",
                    course,
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun StatCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
            Text(label, fontSize = 11.sp, color = MutedColor)
        }
    }
}

@Composable
fun SearchAndFilterSection(
    search: String,
    onSearchChange: (String) -> Unit,
    courseFilter: String,
    onCourseChange: (String) -> Unit,
    onClear: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Search & Filter", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = DarkColor)
        OutlinedTextField(
            value = search,
            onValueChange = onSearchChange,
            label = { Text("Search by dish name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        CourseChips(
            options = listOf("All") + COURSES,
            selected = courseFilter,
            onSelect = onCourseChange
        )
        if (search.isNotEmpty() || courseFilter != "All") {
            OutlinedButton(onClick = onClear) { Text("Clear search & filters") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseChips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(option) }
            )
        }
    }
}

@Composable
fun MenuItemCard(dish: MenuItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    dish.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkColor,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "R" + String.format("%.2f", dish.price),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryColor
                )
            }
            Text(dish.course, fontSize = 13.sp, color = MutedColor)
            Spacer(Modifier.height(4.dp))
            Text(dish.description, fontSize = 14.sp, color = DarkColor)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) { Text("Edit") }
                Button(
                    onClick = onDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) { Text("Delete") }
            }
        }
    }
}

@Composable
fun ItemFormDialog(
    existing: MenuItem?,
    onSave: (String, String, String, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var course by remember { mutableStateOf(existing?.course ?: COURSES[0]) }
    var priceText by remember { mutableStateOf(existing?.price?.toString() ?: "") }

    var nameError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var priceError by remember { mutableStateOf<String?>(null) }

    fun validateAndSave() {
        val price = priceText.replace(',', '.').toDoubleOrNull()
        nameError = if (name.trim().length < 2) "Dish name must be at least 2 characters." else null
        descriptionError =
            if (description.trim().length < 5) "Description must be at least 5 characters." else null
        priceError =
            if (price == null || price <= 0) "Enter a price greater than 0 (numbers only)." else null

        if (nameError == null && descriptionError == null && priceError == null && price != null) {
            onSave(name.trim(), description.trim(), course, price)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Menu Item" else "Edit Menu Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Dish name") },
                    isError = nameError != null,
                    supportingText = { nameError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    isError = descriptionError != null,
                    supportingText = { descriptionError?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Course", fontWeight = FontWeight.SemiBold)
                CourseChips(options = COURSES, selected = course, onSelect = { course = it })
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it },
                    label = { Text("Price (R)") },
                    isError = priceError != null,
                    supportingText = { priceError?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { validateAndSave() }) {
                Text(if (existing == null) "Add Item" else "Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}