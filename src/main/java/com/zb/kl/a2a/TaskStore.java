package com.zb.kl.a2a;



import com.zb.kl.kldtmetadata.a2a.domain.entity.Task;

import java.util.List;

/**
 * 
 * @date 2025/4/28 23:14
 * @desc
 */
public interface TaskStore {


    void insert(Task task);

    void delete(String taskId);

    void deleteBySessionId(String sessionId);

    void update(Task task);

    Task query(String taskId);

    List<Task> queryBySessionId(String sessionId);


}
