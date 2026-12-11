package com.example.myapplication

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class Task(
    val id: Long,
    val title: String,
    val isDone: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val darkTheme = isSystemInDarkTheme()
            val colorScheme = if (darkTheme) {
                darkColorScheme(
                    primary = Color.White,
                    onPrimary = Color.Black,
                    background = Color.Black,
                    onBackground = Color.White,
                    surface = Color.Black,
                    onSurface = Color.White,
                    outline = Color.White
                )
            } else {
                lightColorScheme(
                    primary = Color.Black,
                    onPrimary = Color.White,
                    background = Color.White,
                    onBackground = Color.Black,
                    surface = Color.White,
                    onSurface = Color.Black,
                    outline = Color.Black
                )
            }

            MaterialTheme(colorScheme = colorScheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TodoScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tasks = remember { mutableStateListOf<Task>() }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val loadedTasks = withContext(Dispatchers.IO) {
            loadTasks(context)
        }
        tasks.addAll(loadedTasks)
        isLoading = false
    }

    var isAdding by remember { mutableStateOf(false) }
    var taskText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    if (isAdding) {
        BackHandler {
            isAdding = false
            taskText = ""
        }
    }

    LaunchedEffect(isAdding) {
        if (isAdding) {
            focusRequester.requestFocus()
        }
    }

    Scaffold(
        topBar = {
            // Show the top-right plus sign only when we have tasks and aren't currently adding one
            if (!isLoading && tasks.isNotEmpty() && !isAdding) {
                TopAppBar(
                    title = { 
                        Text(
                            "TASKS", 
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        ) 
                    },
                    actions = {
                        IconButton(onClick = { isAdding = true }) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Task",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.onBackground
                )
            } else if (isAdding) {
                // Input mode: View to write your task
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(100.dp),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "add your todo",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                    OutlinedTextField(
                        value = taskText,
                        onValueChange = { taskText = it },
                        placeholder = { Text("Write your todo here...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onBackground,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                            cursorColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                    Spacer(modifier = Modifier.height(32.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TextButton(
                            onClick = {
                                isAdding = false
                                taskText = ""
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onBackground)
                        ) {
                            Text("CANCEL")
                        }
                        Button(
                            onClick = {
                                if (taskText.isNotBlank()) {
                                    val newTask = Task(
                                        id = System.currentTimeMillis(),
                                        title = taskText.trim()
                                    )
                                    tasks.add(newTask)
                                    scope.launch(Dispatchers.IO) {
                                        saveTasks(context, tasks.toList())
                                    }
                                    taskText = ""
                                    isAdding = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onBackground,
                                contentColor = MaterialTheme.colorScheme.background
                            ),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text("ADD")
                        }
                    }
                }
            } else if (tasks.isEmpty()) {
                // Initial State: Big plus sign in the middle
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    IconButton(
                        onClick = { isAdding = true },
                        modifier = Modifier.size(120.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add first task",
                            modifier = Modifier.size(100.dp),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "add your todo",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            } else {
                // List State: Show the added tasks
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                ) {
                    items(tasks, key = { it.id }) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                contentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val index = tasks.indexOfFirst { it.id == task.id }
                                        if (index != -1) {
                                            tasks[index] = tasks[index].copy(isDone = !tasks[index].isDone)
                                            val tasksSnapshot = tasks.toList()
                                            scope.launch(Dispatchers.IO) {
                                                saveTasks(context, tasksSnapshot)
                                            }
                                        }
                                    }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = task.title,
                                    modifier = Modifier.weight(1f),
                                    style = if (task.isDone)
                                        MaterialTheme.typography.bodyLarge.copy(textDecoration = TextDecoration.LineThrough)
                                    else
                                        MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )

                                IconButton(
                                    onClick = {
                                        tasks.remove(task)
                                        val tasksSnapshot = tasks.toList()
                                        scope.launch(Dispatchers.IO) {
                                            saveTasks(context, tasksSnapshot)
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Task",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun saveTasks(context: Context, tasks: List<Task>) {
    val jsonArray = JSONArray()
    tasks.forEach { task ->
        val obj = JSONObject()
        obj.put("id", task.id)
        obj.put("title", task.title)
        obj.put("isDone", task.isDone)
        jsonArray.put(obj)
    }
    context.getSharedPreferences("TodoData", Context.MODE_PRIVATE).edit {
        putString("tasks", jsonArray.toString())
    }
}

fun loadTasks(context: Context): List<Task> {
    val prefs = context.getSharedPreferences("TodoData", Context.MODE_PRIVATE)
    val savedData = prefs.getString("tasks", "[]") ?: "[]"
    val jsonArray = JSONArray(savedData)
    val taskList = mutableListOf<Task>()
    for (i in 0 until jsonArray.length()) {
        try {
            val obj = jsonArray.getJSONObject(i)
            taskList.add(
                Task(
                    id = obj.getLong("id"),
                    title = obj.getString("title"),
                    isDone = obj.getBoolean("isDone")
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    return taskList
}

@Preview(showBackground = true, name = "Light Mode")
@Composable
fun TodoScreenPreviewLight() {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color.Black,
            onPrimary = Color.White,
            background = Color.White,
            onBackground = Color.Black,
            surface = Color.White,
            onSurface = Color.Black,
            outline = Color.Black
        )
    ) {
        TodoScreen()
    }
}

@Preview(showBackground = true, name = "Dark Mode")
@Composable
fun TodoScreenPreviewDark() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color.White,
            onPrimary = Color.Black,
            background = Color.Black,
            onBackground = Color.White,
            surface = Color.Black,
            onSurface = Color.White,
            outline = Color.White
        )
    ) {
        TodoScreen()
    }
}
