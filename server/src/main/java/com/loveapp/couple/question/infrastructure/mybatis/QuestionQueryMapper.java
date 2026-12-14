package com.loveapp.couple.question.infrastructure.mybatis;

import com.loveapp.couple.question.application.query.DimensionAggregate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface QuestionQueryMapper {
    List<DimensionAggregate> findCoupleDimensionAggregates(@Param("coupleId") long coupleId);
}
