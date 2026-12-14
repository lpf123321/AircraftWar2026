package edu.hitsz.cloud;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.R;

/**
 * 云排行榜列表适配器。
 */
public final class CloudRankAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private final Context context;
    private final List<CloudRecord> records = new ArrayList<>();

    public CloudRankAdapter(Context context) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
    }

    public void setData(List<CloudRecord> newRecords) {
        records.clear();
        if (newRecords != null) {
            records.addAll(newRecords);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return records.size();
    }

    @Override
    public CloudRecord getItem(int position) {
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
            convertView = inflater.inflate(R.layout.item_cloud_rank, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        CloudRecord record = getItem(position);
        convertView.setBackgroundResource(position == 0
                ? R.drawable.bg_rank_row_first
                : R.drawable.bg_rank_row);
        holder.rank.setText(String.valueOf(position + 1));
        holder.name.setText(record.getName());
        holder.score.setText(String.valueOf(record.getScore()));
        holder.difficulty.setText(difficultyLabel(record.getDifficulty()));
        holder.time.setText(record.getTime());
        return convertView;
    }

    private String difficultyLabel(String difficulty) {
        if ("EASY".equals(difficulty)) {
            return context.getString(R.string.menu_easy);
        }
        if ("HARD".equals(difficulty)) {
            return context.getString(R.string.menu_hard);
        }
        return context.getString(R.string.menu_normal);
    }

    private static final class ViewHolder {
        private final TextView rank;
        private final TextView name;
        private final TextView score;
        private final TextView difficulty;
        private final TextView time;

        ViewHolder(View itemView) {
            rank = itemView.findViewById(R.id.tvCloudRank);
            name = itemView.findViewById(R.id.tvCloudName);
            score = itemView.findViewById(R.id.tvCloudScore);
            difficulty = itemView.findViewById(R.id.tvCloudDifficulty);
            time = itemView.findViewById(R.id.tvCloudTime);
        }
    }
}
