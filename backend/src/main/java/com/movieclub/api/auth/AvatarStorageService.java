package com.movieclub.api.auth;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class AvatarStorageService {
    private static final long MAX_BYTES=5L*1024*1024;
    private static final Set<String> TYPES=Set.of("image/jpeg","image/png","image/webp","image/gif");
    private final Path directory=Path.of("uploads","avatars").toAbsolutePath().normalize();

    public String save(Long userId, MultipartFile file) {
        if(file==null||file.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Choose an image first");
        if(file.getSize()>MAX_BYTES) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Profile picture must be 5 MB or smaller");
        String type=file.getContentType()==null?"":file.getContentType().toLowerCase(Locale.ROOT);
        if(!TYPES.contains(type)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use a JPG, PNG, WebP, or GIF image");
        String ext=switch(type){case "image/png"->"png";case "image/webp"->"webp";case "image/gif"->"gif";default->"jpg";};
        try {
            Files.createDirectories(directory);
            String name="user-"+userId+"-"+UUID.randomUUID()+"."+ext;
            Path target=directory.resolve(name).normalize();
            if(!target.getParent().equals(directory)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid file name");
            try(var in=file.getInputStream()){Files.copy(in,target,StandardCopyOption.REPLACE_EXISTING);}
            return "/backend/uploads/avatars/"+name;
        } catch(IOException e){throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Profile picture could not be saved");}
    }
    public void deleteManaged(String avatarUrl) {
        if (avatarUrl == null || avatarUrl.isBlank()) return;
        String prefix = "/backend/uploads/avatars/";
        String fallbackPrefix = "/uploads/avatars/";
        String name;
        if (avatarUrl.startsWith(prefix)) name = avatarUrl.substring(prefix.length());
        else if (avatarUrl.startsWith(fallbackPrefix)) name = avatarUrl.substring(fallbackPrefix.length());
        else return;
        if (name.isBlank() || name.contains("/") || name.contains("\\")) return;
        Path target = directory.resolve(name).normalize();
        if (!target.getParent().equals(directory)) return;
        try { Files.deleteIfExists(target); } catch (IOException ignored) {}
    }

}
