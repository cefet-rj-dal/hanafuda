package br.gpca.hanafuda.android;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;

import java.util.ArrayList;

import br.gpca.hanafuda.kernel.Card;

public class CustomAdapterDeck extends ArrayAdapter<Card> {

    private final LayoutInflater inflater;
    private final int resourceId;
    private final int cardWidthPx;
    private final int cardHeightPx;

    public CustomAdapterDeck(Context context, int resource, ArrayList<Card> object, int cardWidthPx, int cardHeightPx) {
        super(context, resource, object);
        this.inflater = LayoutInflater.from(context);
        this.resourceId = resource;
        this.cardWidthPx = cardWidthPx;
        this.cardHeightPx = cardHeightPx;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ImageView image;

        if (convertView == null) {
            convertView = inflater.inflate(resourceId, parent, false);
            image = (ImageView) convertView.findViewById(R.id.image);
            convertView.setTag(image);
        } else {
            image = (ImageView) convertView.getTag();
        }

        ViewGroup.LayoutParams lp = image.getLayoutParams();
        if (lp.width != cardWidthPx || lp.height != cardHeightPx) {
            lp.width = cardWidthPx;
            lp.height = cardHeightPx;
            image.setLayoutParams(lp);
        }

        image.setImageResource(R.drawable.card);

        return convertView;
    }
}
