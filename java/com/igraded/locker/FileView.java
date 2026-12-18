package com.igraded.locker;

public record FileView(Long id, String name, String folder, String ext, String size, String uploaded) {
}
