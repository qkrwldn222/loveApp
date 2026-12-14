package com.loveapp.couple.connection.application;

import com.loveapp.couple.connection.application.port.BlockAccessPort;
import com.loveapp.couple.connection.domain.Block;
import com.loveapp.couple.connection.domain.BlockRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BlockCommandService implements BlockAccessPort {

    private final BlockRepository blockRepository;

    public BlockCommandService(BlockRepository blockRepository) {
        this.blockRepository = blockRepository;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void block(long blockerId, long blockedId) {
        if (blockerId == blockedId) return;
        try {
            blockRepository.save(new Block(blockerId, blockedId));
        } catch (DataIntegrityViolationException ignored) {
            // 이미 차단됨 — 멱등
        }
    }
}
