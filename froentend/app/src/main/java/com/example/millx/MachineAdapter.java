package com.example.millx;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MachineAdapter extends RecyclerView.Adapter<MachineAdapter.MachineViewHolder> {

    private Context context;
    private boolean isAdmin;
    private List<Machine> machineList;
    private List<Machine> machineListFull;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(Machine machine);
    }

    public MachineAdapter(Context context, List<Machine> machineList, OnItemClickListener listener, boolean isAdmin) {
        this.context = context;
        this.machineList = machineList;
        this.machineListFull = new java.util.ArrayList<>(machineList);
        this.listener = listener;
        this.isAdmin = isAdmin;
    }

    // Overloaded constructor for backward compatibility (default to true/admin) or
    // update existing calls
    public MachineAdapter(Context context, List<Machine> machineList, OnItemClickListener listener) {
        this(context, machineList, listener, true);
    }

    public void updateList(List<Machine> list) {
        this.machineList = list;
        this.machineListFull = new java.util.ArrayList<>(list);
        notifyDataSetChanged();
    }

    public void filter(String text) {
        machineList.clear();
        if (text.isEmpty()) {
            machineList.addAll(machineListFull);
        } else {
            text = text.toLowerCase();
            for (Machine item : machineListFull) {
                if (item.getMachineName().toLowerCase().contains(text) ||
                        item.getMachineStatus().toLowerCase().contains(text)) {
                    machineList.add(item);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MachineViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_machine_grid, parent, false);
        return new MachineViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MachineViewHolder holder, int position) {
        Machine machine = machineList.get(position);

        // Name
        String name = machine.getMachineName();
        if (name == null || name.trim().isEmpty()) {
            name = "Unnamed Machine";
        }
        holder.tvMachineName.setText(name);

        // Status Logic
        String status = machine.getMachineStatus();
        if ("Running".equalsIgnoreCase(status) || "active".equalsIgnoreCase(status) || "Available".equalsIgnoreCase(status)) {
            holder.tvStatusBadge.setText("Available");
            holder.tvStatusBadge.setTextColor(context.getResources().getColor(R.color.status_available));
            holder.ivStatusDot.setBackgroundResource(R.drawable.circle_green);
            // holder.statusContainer.setBackgroundResource(R.color.status_available_bg); // Optional
        } else if ("Repair".equalsIgnoreCase(status) || "Failure".equalsIgnoreCase(status)) {
            holder.tvStatusBadge.setText("Repair");
            holder.tvStatusBadge.setTextColor(context.getResources().getColor(R.color.status_repair));
            holder.ivStatusDot.setBackgroundResource(R.drawable.circle_red);
        } else {
            holder.tvStatusBadge.setText("Not Available");
            holder.tvStatusBadge.setTextColor(context.getResources().getColor(R.color.status_unavailable));
            holder.ivStatusDot.setBackgroundResource(R.drawable.circle_red); // Or grey if exists
        }

        // Load Image
        String imagePath = machine.getImage();
        if (imagePath != null && !imagePath.trim().isEmpty()) {
            String cleanPath = imagePath.replace("../", "").trim().replaceAll("^/+", "");
            String fullUrl = (cleanPath.startsWith("http://") || cleanPath.startsWith("https://"))
                    ? cleanPath
                    : ApiClient.BASE_URL + cleanPath;

            com.bumptech.glide.Glide.with(context)
                    .load(fullUrl)
                    .placeholder(R.drawable.ic_speed)
                    .error(R.drawable.ic_speed)
                    .into(holder.ivMachineImage);
        } else {
            holder.ivMachineImage.setImageResource(R.drawable.ic_speed); // Default
        }

        // Click Listener
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(machine);
        });
    }

    @Override
    public int getItemCount() {
        return machineList.size();
    }

    public static class MachineViewHolder extends RecyclerView.ViewHolder {
        TextView tvMachineName, tvStatusBadge;
        View ivStatusDot;
        ImageView ivMachineImage;

        public MachineViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMachineName = itemView.findViewById(R.id.tv_machine_name);
            tvStatusBadge = itemView.findViewById(R.id.tv_status_text);
            ivStatusDot = itemView.findViewById(R.id.view_status_dot);
            ivMachineImage = itemView.findViewById(R.id.iv_machine_image);
        }
    }
}
