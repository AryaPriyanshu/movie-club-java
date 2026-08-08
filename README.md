# 🎬 Movie Club

A Java-based movie club application for managing movies, ratings, reviews, members, and personalized watchlists.

## ✨ Features

- Browse a catalog of movies
- Search movies by title or genre
- Rate movies from 1 to 5
- Write movie reviews
- Add movies to a personal watchlist
- View personalized watchlists
- Rank movies by average user rating
- Object-oriented application architecture
- Interactive command-line interface

## 🛠 Technologies Used

- Java
- Object-Oriented Programming (OOP)
- Java Collections
- Java Streams
- Lambda Expressions
- Optional API

## 📁 Project Structure

```text
movie-club-java/
├── src/
│   └── main/
│       └── java/
│           └── com/
│               └── movieclub/
│                   ├── Main.java
│                   ├── Member.java
│                   ├── Movie.java
│                   └── MovieClub.java
├── .gitignore
├── LICENSE
└── README.md
mkdir -p out
javac -d out src/main/java/com/movieclub/*.java
java -cp out com.movieclub.Main
