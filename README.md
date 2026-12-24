# ✦ Anime Chat

### Your favourite anime characters. Your conversations. Your world.

Anime Chat is an AI-powered platform that lets you interact with your favourite anime characters through immersive, character-driven conversations.

Ever wanted to have a conversation with Levi Ackerman, debate with Light Yagami, or simply talk to your favourite anime character?

Now you can.

Anime Chat brings fictional characters to life through AI, giving each character a distinct personality, conversational style, and unique way of interacting.

🌐 **Live Website:** [Visit Anime Chat](https://animechat-final.onrender.com)

---

## ✨ Features

- **AI-Powered Conversations:** Chat with anime characters using Google's Gemini API.
- **Character Personalities:** Each character has their own personality, tone, behaviour, and conversational style.
- **Conversation History:** Access your previous conversations whenever you need them.
- **Long-Term Memory:** Preserve important conversational context to make interactions more continuous.
- **Multiple Characters:** Explore and interact with characters from different anime universes.
- **New Conversations:** Start fresh conversations with your favourite characters.
- **Conversation Management:** Rename and delete conversations to keep things organised.
- **User-Friendly Interface:** A clean, immersive interface designed to make conversations enjoyable.
- **Responsive Design:** Access the platform across different screen sizes.

---

## 🎭 Characters

Anime Chat brings together characters from different anime series.

Some of the characters include:

| Character | Anime |
|---|---|
| Levi Ackerman | Attack on Titan |
| Eren Yeager | Attack on Titan |
| Mikasa Ackerman | Attack on Titan |
| Light Yagami | Death Note |
| L Lawliet | Death Note |
| Kiyotaka Ayanokoji | Classroom of the Elite |
| Madara Uchiha | Naruto |
| Gaara | Naruto |
| Izuku Midoriya | My Hero Academia |
| Akaza | Demon Slayer |
| Armin Arlert | Attack on Titan |

*More characters and interactions will be added as the platform evolves.*

---

## 🛠️ Tech Stack

**Frontend**
- HTML5
- CSS3
- JavaScript

**Backend**
- Java 21
- Spring Boot
- Maven

**Database**
- MySQL
- Railway (Database Hosting)

**AI Integration**
- Google Gemini API

**Deployment & Tools**
- Render
- Docker
- Git & GitHub
- MySQL Workbench
- IntelliJ IDEA / VS Code

---

## ⚙️ Getting Started

Want to run Anime Chat locally? Follow these steps.

### Prerequisites

Make sure you have the following installed:

- Java 21 or later
- Maven
- MySQL
- Git
- A Google Gemini API key

### 1. Clone the repository

```bash
git clone YOUR_REPOSITORY_URL
```

```bash
cd anime-chat
```

### 2. Configure environment variables

Create a `.env` file or configure the required environment variables in your development environment.

Example configuration:

```env
DB_URL=jdbc:mysql://localhost:3306/anime_chat
DB_USERNAME=your_username
DB_PASSWORD=your_password

GEMINI_API_KEY=your_api_key

PORT=8080
SESSION_COOKIE_SECURE=false
```

Make sure your environment variable names match those used in your application configuration.

**Important:** Never commit API keys, database credentials, or other sensitive information to GitHub.

### 3. Run the application

Using Maven:

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

### 4. Open the application

Visit:

```text
http://localhost:8080
```

You're ready to start chatting!

---

## 📁 Project Structure

```text
anime-chat/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── ...          # Backend source code
│   │   │
│   │   └── resources/
│   │       ├── static/      # CSS, JavaScript, images
│   │       ├── templates/   # HTML templates
│   │       └── application.yml
│   │
│   └── test/                # Test files
│
├── pom.xml
├── Dockerfile
├── .gitignore
└── README.md
```

---

## 🚀 What's Next?

Anime Chat is an evolving project. There are plenty of ideas and improvements planned for the platform.

Some areas of future development include:

- Expanding the character collection.
- Improving character memory and conversational continuity.
- Introducing more interactive features.
- Enhancing the overall user experience.
- Optimising AI responses and performance.

---

## 🤝 Contributions

Anime Chat is a growing project, and contributions, suggestions, and feedback are always appreciated.

If you have ideas for new characters, features, or improvements, feel free to open an issue or submit a pull request.

1. Fork the repository.
2. Create a new branch.
3. Make your changes and submit a pull request.

---

## ⚠️ Disclaimer

Anime Chat is an independent fan-made project created for entertainment and educational purposes.

All anime characters, names, and associated intellectual properties belong to their respective creators and copyright holders.

This project is not affiliated with, endorsed by, or officially associated with any anime studio, publisher, or intellectual property owner.

AI-generated responses are fictional interpretations of characters and do not represent official dialogue or canon material.

---

## 💙 A Note

Built with curiosity, creativity, and a love for anime.

**Because sometimes, the best conversations are with characters who don't actually exist.**

⭐ If you enjoy Anime Chat, consider giving this repository a star!
