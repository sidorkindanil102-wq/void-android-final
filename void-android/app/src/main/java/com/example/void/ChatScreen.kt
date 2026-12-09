                            }
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "Сегодня",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(10.dp, 4.dp)
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    MessageBubble(message = msg, onDelete = { messages.removeAll { it.id == msg.id } })
                }
            }
        }
    }
    if (showContactProfile) ContactProfileDialog(chat = chat, onDismiss = { showContactProfile = false })
    if (showVideoCamera) {
        VideoCircleRecorderDialog(
            onVideoRecorded = { uri ->
                showVideoCamera = false
                appendMessage(Message(text = "", isMe = true, type = MessageType.Video(uri.toString())))
            },
            onDismiss = { showVideoCamera = false }
        )
    }
}
                            }
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize().padding(padding)
            ) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "Сегодня",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).padding(10.dp, 4.dp)
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    MessageBubble(message = msg, onDelete = { messages.removeAll { it.id == msg.id } })
                }
            }
        }
    }
    if (showContactProfile) ContactProfileDialog(chat = chat, onDismiss = { showContactProfile = false })
    if (showVideoCamera) {
        VideoCircleRecorderDialog(
            onVideoRecorded = { uri ->
                showVideoCamera = false
                appendMessage(Message(text = "", isMe = true, type = MessageType.Video(uri.toString())))
            },
            onDismiss = { showVideoCamera = false }
        )
    }
}
