package edu.hitsz.scoreboard;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.R;
import edu.hitsz.record.Record;

/**
 * 排行榜列表适配器，对排行榜列表进行管理
 *
 * <p>使用 BaseAdapter + ViewHolder 复用行 View：
 * convertView 为空时加载 item_rank.xml 并缓存控件，否则直接复用。</p>
 */
public class RankAdapter extends BaseAdapter {

    public interface OnDeleteClickListener {
        void onDelete(Record record, int position);
    }

    private final LayoutInflater inflater;
    private final List<Record> records;
    private final OnDeleteClickListener deleteListener;

    private static final int COLOR_GOLD = 0xFFFFC107;
    private static final int COLOR_SILVER = 0xFFB0BEC5;
    private static final int COLOR_BRONZE = 0xFFD2691E;
    private static final int COLOR_NORMAL = 0xFF546E7A;

    public RankAdapter(Context context, List<Record> records,
                       OnDeleteClickListener deleteListener) {
        this.inflater = LayoutInflater.from(context);
        this.records = new ArrayList<>();
        if (records != null) {
            this.records.addAll(records);
        }
        this.deleteListener = deleteListener;
    }

    /**ListView 通过它知道要显示多少行*/
    @Override
    public int getCount() {
        return records.size();
    }

    /**返回指定位置的 Record*/
    @Override
    public Record getItem(int position) {
        return records.get(position);
    }


    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_rank, parent, false); // 加载单行
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Record record = getItem(position);
        holder.bind(record, position, deleteListener);
        return convertView;
    }

    /**
     * 替换全部数据并刷新列表。
     */
    public void setData(List<Record> newRecords) {
        records.clear();
        if (newRecords != null) {
            records.addAll(newRecords);
        }
        notifyDataSetChanged();
    }

    /**
     * 删除一条记录并刷新列表。
     */
    public void removeRecord(Record record) {
        if (records.remove(record)) {
            notifyDataSetChanged();
        }
    }

    private static class ViewHolder {
        private final View rowCard;
        private final TextView rank;
        private final TextView name;
        private final TextView time;
        private final TextView score;
        private final TextView delete;

        ViewHolder(View itemView) {
            rowCard = itemView.findViewById(R.id.rankRowCard);
            rank = itemView.findViewById(R.id.tvRank);
            name = itemView.findViewById(R.id.tvName);
            time = itemView.findViewById(R.id.tvTime);
            score = itemView.findViewById(R.id.tvScore);
            delete = itemView.findViewById(R.id.tvDelete);
        }

        void bind(Record record, int position, OnDeleteClickListener listener) {
            rowCard.setBackgroundResource(position == 0
                    ? R.drawable.bg_rank_row_first
                    : R.drawable.bg_rank_row);

            rank.setText(String.valueOf(position + 1));
            rank.setBackground(createBadge(position));

            name.setText(record.getUserName() == null ? "" : record.getUserName());
            score.setText(String.valueOf(record.getScore()));

            String timeText = record.getTime();
            if (timeText == null || timeText.isEmpty()) {
                time.setVisibility(View.GONE);
            } else {
                time.setVisibility(View.VISIBLE);
                time.setText(timeText);
            }

            delete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDelete(record, position);
                }
            });
        }

        private GradientDrawable createBadge(int position) {
            int color;
            if (position == 0) {
                color = COLOR_GOLD;
            } else if (position == 1) {
                color = COLOR_SILVER;
            } else if (position == 2) {
                color = COLOR_BRONZE;
            } else {
                color = COLOR_NORMAL;
            }

            GradientDrawable badge = new GradientDrawable();
            badge.setShape(GradientDrawable.OVAL);
            badge.setColor(color);
            badge.setStroke(1, 0x4DFFFFFF);
            return badge;
        }
    }
}
