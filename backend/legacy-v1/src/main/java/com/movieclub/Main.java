package com.movieclub;

import java.util.List;
import java.util.Scanner;

public class Main {
    private static final MovieClub club = new MovieClub();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        seedData();

        System.out.println("=================================");
        System.out.println("        🎬 MOVIE CLUB APP");
        System.out.println("=================================");

        boolean running = true;

        while (running) {
            printMenu();

            System.out.print("Choose an option: ");
            String choice = scanner.nextLine();

            switch (choice) {
                case "1" -> listMovies();
                case "2" -> searchMovies();
                case "3" -> rateMovie();
                case "4" -> reviewMovie();
                case "5" -> addToWatchlist();
                case "6" -> viewWatchlist();
                case "7" -> showTopRated();
                case "0" -> running = false;
                default -> System.out.println("Invalid option. Please try again.");
            }

            System.out.println();
        }

        System.out.println("Thanks for using Movie Club!");
    }

    private static void seedData() {
        Movie m1 = new Movie(1, "Inception", "Science Fiction", 2010);
        Movie m2 = new Movie(2, "The Dark Knight", "Action", 2008);
        Movie m3 = new Movie(3, "Interstellar", "Science Fiction", 2014);
        Movie m4 = new Movie(4, "Parasite", "Thriller", 2019);
        Movie m5 = new Movie(5, "The Social Network", "Drama", 2010);

        m1.addRating(5);
        m1.addRating(4);

        m2.addRating(5);
        m2.addRating(5);

        m3.addRating(5);
        m3.addRating(4);

        m4.addRating(4);
        m4.addRating(5);

        m5.addRating(4);

        club.addMovie(m1);
        club.addMovie(m2);
        club.addMovie(m3);
        club.addMovie(m4);
        club.addMovie(m5);

        club.addMember(new Member(1, "Priyanshu"));
    }

    private static void printMenu() {
        System.out.println("1. View all movies");
        System.out.println("2. Search movies");
        System.out.println("3. Rate a movie");
        System.out.println("4. Review a movie");
        System.out.println("5. Add movie to watchlist");
        System.out.println("6. View my watchlist");
        System.out.println("7. View top-rated movies");
        System.out.println("0. Exit");
    }

    private static void listMovies() {
        System.out.println("\nAvailable Movies:");

        club.getMovies().forEach(System.out::println);
    }

    private static void searchMovies() {
        System.out.print("Enter movie title or genre: ");
        String keyword = scanner.nextLine();

        List<Movie> results = club.searchMovies(keyword);

        if (results.isEmpty()) {
            System.out.println("No movies found.");
            return;
        }

        System.out.println("\nSearch Results:");
        results.forEach(System.out::println);
    }

    private static void rateMovie() {
        listMovies();

        System.out.print("Enter movie ID: ");
        int movieId = Integer.parseInt(scanner.nextLine());

        System.out.print("Enter rating (1-5): ");
        int rating = Integer.parseInt(scanner.nextLine());

        club.findMovieById(movieId).ifPresentOrElse(
                movie -> {
                    movie.addRating(rating);
                    System.out.println("Rating saved.");
                },
                () -> System.out.println("Movie not found.")
        );
    }

    private static void reviewMovie() {
        listMovies();

        System.out.print("Enter movie ID: ");
        int movieId = Integer.parseInt(scanner.nextLine());

        System.out.print("Write your review: ");
        String review = scanner.nextLine();

        club.findMovieById(movieId).ifPresentOrElse(
                movie -> {
                    movie.addReview(review);
                    System.out.println("Review saved.");
                },
                () -> System.out.println("Movie not found.")
        );
    }

    private static void addToWatchlist() {
        Member member = club.findMemberById(1).orElseThrow();

        listMovies();

        System.out.print("Enter movie ID: ");
        int movieId = Integer.parseInt(scanner.nextLine());

        club.findMovieById(movieId).ifPresentOrElse(
                movie -> {
                    member.addToWatchlist(movie);
                    System.out.println(movie.getTitle() + " added to your watchlist.");
                },
                () -> System.out.println("Movie not found.")
        );
    }

    private static void viewWatchlist() {
        Member member = club.findMemberById(1).orElseThrow();

        if (member.getWatchlist().isEmpty()) {
            System.out.println("Your watchlist is empty.");
            return;
        }

        System.out.println("\nPriyanshu's Watchlist:");
        member.getWatchlist().forEach(System.out::println);
    }

    private static void showTopRated() {
        System.out.println("\nTop-Rated Movies:");
        club.topRatedMovies().forEach(System.out::println);
    }
}
