package com.product_inventory_service.product_inventory_service.service;
import com.clinic.storage.LocalImageStorage;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;
import java.io.IOException;
@Service
@RequiredArgsConstructor
public class ImageUploadService {
  private final LocalImageStorage storage;
  public String uploadImage(MultipartFile file) throws IOException { return storage.store(file, false); }
  public String uploadImage(MultipartFile file, String folder, String type) throws IOException { return storage.store(file, true); }
  public void deleteImage(String id) throws IOException { storage.delete(id); }
}
