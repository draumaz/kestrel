package xyz.draumaz.kestrel.feature.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import xyz.draumaz.kestrel.app
import xyz.draumaz.kestrel.feature.inbox.SubredditAuthorAvatar
import xyz.draumaz.kestrel.feature.inbox.inGroup
import xyz.draumaz.kestrel.feature.inbox.inboxPreview
import xyz.draumaz.kestrel.model.Comment
import xyz.draumaz.kestrel.nav.LocalNavigator
import xyz.draumaz.kestrel.ui.theme.LocalVoteColors
import xyz.draumaz.kestrel.ui.subredditName
import xyz.draumaz.kestrel.core.compactNumber
import xyz.draumaz.kestrel.core.timeAgo

/**
 * One comment in a profile's Comments list (#321), as the Inbox's rows (#315): the
 * subreddit's picture with the author's on its corner, "r/sub · time · score", the
 * post's title and the comment. Connected to its neighbours ([index] of [count]).
 */
@Composable
internal fun ProfileCommentRow(comment: Comment, index: Int, count: Int) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    // Your votes from threads (this list is Reddit's copy from when it loaded).
    val votes by app.commentVotes.state.collectAsStateWithLifecycle()
    val icons by app.authorAvatars.icons.collectAsStateWithLifecycle()
    val vote = votes[comment.id]
    val likes = if (vote != null) vote.likes else comment.likes
    val score = vote?.score ?: comment.score
    val voteColors = LocalVoteColors.current
    LaunchedEffect(comment.author) { app.authorAvatars.want(comment.author, comment.authorFullname.ifEmpty { null }) }

    val bg = cs.surfaceContainerLow
    val preview = remember(comment.body) { inboxPreview(comment.body) }
    Row(
        Modifier.inGroup(index, count, side = 2.dp).fillMaxWidth().background(bg)
            .clickable { openPermalink(nav, comment.permalink) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        SubredditAuthorAvatar(comment.subreddit, comment.author, icons[comment.author.lowercase()], bg)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = cs.onSurface)) { append(subredditName(comment.subreddit)) }
                    append(" · ${timeAgo(comment.createdUtc)} · ")
                    withStyle(SpanStyle(color = when (likes) { true -> voteColors.up; false -> voteColors.down; null -> cs.onSurfaceVariant })) {
                        append("${compactNumber(score)} pts")
                    }
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontSize = 12.5.sp,
                color = cs.onSurfaceVariant,
            )
            if (comment.linkTitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(comment.linkTitle, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            Text(preview, maxLines = 3, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, color = cs.onSurfaceVariant)
        }
    }
}
