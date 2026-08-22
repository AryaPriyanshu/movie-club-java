"use client";

import {
  KeyboardEvent,
  useEffect,
  useId,
  useRef,
  useState,
} from "react";
import Image from "next/image";

export type MovieSuggestion = {
  tmdbId: number;
  title: string;
  overview: string;
  posterUrl: string | null;
  backdropUrl: string | null;
  releaseDate: string | null;
  tmdbRating: number | null;
  tmdbVoteCount: number | null;
  popularity: number | null;
  originalLanguage?: string | null;
};

type Props = {
  value: string;
  onChange: (value: string) => void;
  onSelect?: (movie: MovieSuggestion) => void;
  placeholder?: string;
  ariaLabel?: string;
  className?: string;
};

/*
 * Shared across every MovieAutocomplete instance.
 *
 * If the same query has already been searched somewhere in the app,
 * another search box can reuse it immediately.
 */
const suggestionCache = new Map<string, MovieSuggestion[]>();

export default function MovieAutocomplete({
  value,
  onChange,
  onSelect,
  placeholder = "Search movies…",
  ariaLabel = "Search movies",
  className = "",
}: Props) {
  const [results, setResults] = useState<MovieSuggestion[]>([]);
  const [open, setOpen] = useState(false);
  const [loading, setLoading] = useState(false);
  const [activeIndex, setActiveIndex] = useState(-1);

  const rootRef = useRef<HTMLDivElement>(null);
  const listboxId = useId();
  const abortRef = useRef<AbortController | null>(null);
  const requestIdRef = useRef(0);

  useEffect(() => {
    const query = value.trim();
    const cacheKey = query.toLowerCase();

    requestIdRef.current += 1;
    const requestId = requestIdRef.current;
    abortRef.current?.abort();

    if (query.length < 3) return;

    const controller = new AbortController();
    abortRef.current = controller;

    const timer = window.setTimeout(async () => {
      setOpen(true);
      setActiveIndex(-1);

      const cached = suggestionCache.get(cacheKey);
      if (cached) {
        setResults(cached);
        setLoading(false);
        return;
      }

      setLoading(true);
      try {
        const response = await fetch(
          `/backend/api/v1/catalog/suggest?query=${encodeURIComponent(query)}`,
          { cache: "no-store", signal: controller.signal }
        );

        if (!response.ok) {
          throw new Error(`Autocomplete failed (${response.status})`);
        }

        const suggestions: MovieSuggestion[] = await response.json();
        if (requestId !== requestIdRef.current) return;

        const finalResults = suggestions.slice(0, 8);
        suggestionCache.set(cacheKey, finalResults);
        setResults(finalResults);
        setActiveIndex(-1);
      } catch (error) {
        if (error instanceof DOMException && error.name === "AbortError") return;
        if (requestId === requestIdRef.current) setActiveIndex(-1);
      } finally {
        if (requestId === requestIdRef.current && !controller.signal.aborted) {
          setLoading(false);
        }
      }
    }, 150);

    return () => {
      window.clearTimeout(timer);
      controller.abort();
    };
  }, [value]);

  const suggestionsOpen = value.trim().length >= 3 && open;

  useEffect(() => {
    function closeOutside(event: MouseEvent) {
      if (
        rootRef.current &&
        !rootRef.current.contains(event.target as Node)
      ) {
        setOpen(false);
        setActiveIndex(-1);
      }
    }

    document.addEventListener("mousedown", closeOutside);

    return () => {
      document.removeEventListener(
        "mousedown",
        closeOutside
      );
    };
  }, []);

  function selectMovie(movie: MovieSuggestion) {
    abortRef.current?.abort();
    requestIdRef.current += 1;

    onChange(movie.title);

    setResults((current) => current);
    setOpen(false);
    setLoading(false);
    setActiveIndex(-1);

    onSelect?.(movie);
  }

  function handleKeyDown(
    event: KeyboardEvent<HTMLInputElement>
  ) {
    if (event.key === "Escape") {
      setOpen(false);
      setActiveIndex(-1);
      return;
    }

    if (!suggestionsOpen || results.length === 0) {
      return;
    }

    if (event.key === "ArrowDown") {
      event.preventDefault();

      setActiveIndex((current) =>
        current < results.length - 1
          ? current + 1
          : 0
      );

      return;
    }

    if (event.key === "ArrowUp") {
      event.preventDefault();

      setActiveIndex((current) =>
        current > 0
          ? current - 1
          : results.length - 1
      );

      return;
    }

    if (
      event.key === "Enter" &&
      activeIndex >= 0
    ) {
      event.preventDefault();
      selectMovie(results[activeIndex]);
    }
  }

  return (
    <div
      ref={rootRef}
      className={`movieAutocomplete ${className}`.trim()}
    >
      <input
        value={value}
        onChange={(event) => {
          const nextValue = event.target.value;

          onChange(nextValue);

          if (nextValue.trim().length >= 3) {
            setOpen(true);
          }
        }}
        onFocus={() => {
          if (value.trim().length >= 3) {
            setOpen(true);
          }
        }}
        onKeyDown={handleKeyDown}
        placeholder={placeholder}
        aria-label={ariaLabel}
        role="combobox"
        autoComplete="off"
        aria-expanded={suggestionsOpen}
        aria-controls={listboxId}
        aria-autocomplete="list"
      />

      {suggestionsOpen && (
        <div id={listboxId} className="movieAutocompleteMenu" role="listbox">
          {/*
           * Only show the large searching state when we genuinely
           * have nothing useful to display yet.
           */}
          {loading && results.length === 0 && (
            <div className="movieAutocompleteStatus movieAutocompleteLoading">
              <span className="autocompletePulse" />
              Searching movies…
            </div>
          )}

          {/*
           * When old suggestions are already visible, loading becomes
           * a tiny unobtrusive update indicator.
           */}
          {loading && results.length > 0 && (
            <div className="movieAutocompleteUpdating">
              <span className="autocompletePulse" />
              Updating…
            </div>
          )}

          {results.map((movie, index) => (
            <button
              type="button"
              key={movie.tmdbId}
              className={
                index === activeIndex
                  ? "movieAutocompleteItem active"
                  : "movieAutocompleteItem"
              }
              onMouseEnter={() =>
                setActiveIndex(index)
              }
              onClick={() => selectMovie(movie)}
              role="option"
              aria-selected={index === activeIndex}
            >
              {movie.posterUrl ? (
                <Image
                  src={movie.posterUrl}
                  alt=""
                  width={42}
                  height={58}
                />
              ) : (
                <div className="movieAutocompletePosterFallback">
                  M
                </div>
              )}

              <div className="movieAutocompleteInfo">
                <strong>{movie.title}</strong>

                <span>
                  {movie.releaseDate
                    ? movie.releaseDate.slice(0, 4)
                    : "Year unknown"}

                  {movie.tmdbRating != null
                    ? ` · ★ ${movie.tmdbRating.toFixed(1)}`
                    : ""}
                </span>
              </div>
            </button>
          ))}

          {!loading && results.length === 0 && (
            <div className="movieAutocompleteStatus">
              No movies found
            </div>
          )}
        </div>
      )}
    </div>
  );
}
