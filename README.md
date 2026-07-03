# IsKahoot

A distributed multiplayer quiz game inspired by **Kahoot!**, developed in Java for the **Concurrent and Distributed Programming** course at ISCTE.

The project explores core concepts of concurrent and distributed systems by implementing a real-time client-server application where multiple teams compete simultaneously while the server coordinates synchronization, communication, scoring and game state.

---

## Features

- Multiplayer client-server architecture
- Multiple game sessions
- Team-based gameplay
- Individual and team questions
- Real-time scoreboard
- Countdown timer
- JSON question database
- Java Swing graphical interface
- Server command-line interface
- Custom synchronization primitives

---

## Technologies

- Java
- Java Swing
- TCP Sockets
- Multithreading
- Gson
- Object-Oriented Programming

---

## Project Structure

```
src
├── Client
│   ├── Player.java
│   └── Team.java
│
├── Game_GUI
│   └── GameView.java
│
├── GameState
│   └── GameHandler.java
│
├── Question
│   ├── FileReader.java
│   └── Question.java
│
├── Server
│   ├── AcceptClient.java
│   └── Host.java
│
└── Synchronization
    ├── ModifiedCountdownLatch.java
    └── ModifiedCyclicBarrier.java
```

---

## Main Components

### Server

Responsible for:

- Creating new games
- Accepting client connections
- Managing multiple game sessions
- Synchronizing players
- Broadcasting questions
- Calculating scores
- Ending games

### Client

Represents each connected player.

Responsible for:

- Connecting to the server
- Sending answers
- Receiving questions
- Displaying the game interface
- Showing rankings and scores

### Game State

Maintains the state of each game independently.

Responsible for:

- Current question
- Players
- Teams
- Scores
- Game progression

### Synchronization

Custom synchronization mechanisms developed without using Java's built-in concurrent utilities.

Includes:

- Modified Countdown Latch
- Modified Cyclic Barrier

These components coordinate:

- Round start
- Player responses
- Team synchronization
- End-of-round processing

### Questions

Questions are loaded dynamically from a JSON file using Gson.

Each question contains:

- Statement
- Multiple-choice answers
- Correct answer
- Point value

---

## Game Flow

```
Server starts
        │
        ▼
Create Game
        │
        ▼
Players Join
        │
        ▼
All Players Connected
        │
        ▼
Question Broadcast
        │
        ▼
Players Submit Answers
        │
        ▼
Synchronization
        │
        ▼
Score Calculation
        │
        ▼
Leaderboard Update
        │
        ▼
Next Question
        │
        ▼
Final Ranking
```

---

## Concurrency Concepts

This project demonstrates practical application of:

- Thread Management
- TCP Client-Server Communication
- Synchronization
- Monitors
- Locks
- Condition Variables
- Countdown Latches
- Cyclic Barriers
- Shared State Management
- Distributed Systems

---

## Skills Developed

- Java
- Concurrent Programming
- Distributed Computing
- TCP/IP Networking
- Multithreading
- Software Architecture
- Synchronization Algorithms
- GUI Development
- Object-Oriented Design

---

## Learning Outcomes

During this project we designed and implemented a distributed multiplayer application capable of coordinating multiple clients simultaneously while ensuring thread-safe communication and synchronization across different game sessions.

The project provided practical experience in building scalable concurrent software and implementing synchronization primitives from scratch.

---

## Course

**Concurrent and Distributed Programming (PCD)**

ISCTE – Instituto Universitário de Lisboa
