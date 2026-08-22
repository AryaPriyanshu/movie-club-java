CREATE TABLE movies (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    genre VARCHAR(100) NOT NULL,
    release_year INTEGER NOT NULL CHECK (release_year >= 1888)
);

CREATE INDEX idx_movies_title_lower ON movies (LOWER(title));
CREATE INDEX idx_movies_genre_lower ON movies (LOWER(genre));

INSERT INTO movies (title, genre, release_year) VALUES
('Inception', 'Science Fiction', 2010),
('The Dark Knight', 'Action', 2008),
('Interstellar', 'Science Fiction', 2014),
('Parasite', 'Thriller', 2019),
('The Social Network', 'Drama', 2010);
