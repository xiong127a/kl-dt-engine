package com.zb.kl.a2a;

import com.zb.kl.kldtmetadata.a2a.domain.Nullable;
import com.zb.kl.kldtmetadata.a2a.domain.entity.Artifact;
import com.zb.kl.kldtmetadata.a2a.domain.entity.Message;
import com.zb.kl.kldtmetadata.a2a.domain.entity.TaskState;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 
 * @date 2025/4/30 23:36
 * @desc
 */
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
public class StreamData {
    private TaskState state;
    @Nullable
    private Message message;
    @Nullable
    private Artifact artifact;
    /**
     * indicate stream whether end
     * so the endStream of last StreamData must be true
     */
    private boolean endStream;
}
