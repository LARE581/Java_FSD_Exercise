package com.example.approval.service;

import com.example.approval.repository.RequestRepository;
import java.time.Year;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RequestNumberService {

    private final RequestRepository requestRepository;

    public synchronized String nextRequestNumber() {
        String prefix = "REQ-" + Year.now().getValue() + "-";
        long count = requestRepository.countByRequestNoStartingWith(prefix);
        return prefix + String.format("%06d", count + 1);
    }
}
