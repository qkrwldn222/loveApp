package com.loveapp.couple.question.application;

import com.loveapp.couple.question.application.port.PreferenceSignalPort;
import com.loveapp.couple.question.domain.PreferenceSignal;
import com.loveapp.couple.question.domain.PreferenceSignalRepository;
import com.loveapp.couple.question.infrastructure.mybatis.QuestionQueryMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PreferenceSignalService implements PreferenceSignalPort {

    private final PreferenceSignalRepository signalRepository;
    private final QuestionQueryMapper questionQueryMapper;

    public PreferenceSignalService(PreferenceSignalRepository signalRepository,
                                   QuestionQueryMapper questionQueryMapper) {
        this.signalRepository = signalRepository;
        this.questionQueryMapper = questionQueryMapper;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void record(RecordSignalCommand cmd) {
        signalRepository.save(new PreferenceSignal(
                cmd.userId(), cmd.coupleId(), cmd.dimension(), cmd.value(), 1.0, cmd.source()));
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<PreferenceSignalPort.DimensionAggregateView> findCoupleDimensionAggregates(long coupleId) {
        return questionQueryMapper.findCoupleDimensionAggregates(coupleId).stream()
                .map(a -> new PreferenceSignalPort.DimensionAggregateView(
                        a.getDimension(), a.getUserCount(), a.getMinAvg(), a.getMaxAvg()))
                .toList();
    }
}
